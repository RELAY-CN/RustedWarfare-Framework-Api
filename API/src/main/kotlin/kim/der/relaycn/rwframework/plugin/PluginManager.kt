package kim.der.relaycn.rwframework.plugin

import kim.der.relaycn.rwframework.protocol.GameProtocol
import kim.der.relaycn.rwframework.protocol.GameProtocolFactory
import kim.der.relaycn.rwframework.ui.GameUi
import kim.der.relaycn.rwframework.ui.GameUiFactory
import kim.der.relaycn.rwframework.ui.GameClient
import kim.der.relaycn.rwframework.ui.UiHost
import java.lang.reflect.Modifier

/** 注册、依赖与使用租约共用同一事实源，禁止卸载仍在使用的插件。 */
class PluginManager(private val services: PluginServices) : AutoCloseable {
    private class Scope(val plugin: GamePlugin, val descriptor: PluginDescriptor) {
        val uis = linkedMapOf<String, GameUiFactory>()
        val protocols = linkedMapOf<String, GameProtocolFactory>()
        val settings = mutableListOf<PluginSettings>()
        var leases = 0
    }
    private val thread = Thread.currentThread()
    private val loaded = linkedMapOf<String, Scope>()
    private var closed = false
    private var loading = false

    fun plugins(): List<PluginDescriptor> { checkThread(); return loaded.values.map { it.descriptor } }
    fun uiIds(): Set<String> { checkThread(); return loaded.values.flatMap { it.uis.keys }.toSet() }
    fun protocolIds(): Set<String> { checkThread(); return loaded.values.flatMap { it.protocols.keys }.toSet() }
    fun preferredProtocol(): String? {
        checkThread()
        val candidates = loaded.values.flatMap { it.protocols.values }.filter { it.preferred }
        check(candidates.size <= 1) { "Select a protocol explicitly: ${candidates.map { it.id }}" }
        return candidates.singleOrNull()?.id
    }
    fun decorateClient(client: GameClient, host: UiHost): PluginGameClient {
        checkReady()
        val scopes = loaded.values.filter { it.settings.isNotEmpty() }
        scopes.forEach { it.leases++ }
        try {
            return PluginGameClient(client, host, scopes.flatMap { it.settings },
                services.find(GameSettings::class.java) ?: client as? GameSettings) {
                checkThread(); scopes.forEach { it.leases-- }
            }
        } catch (failure: Throwable) {
            scopes.forEach { it.leases-- }
            throw failure
        }
    }

    fun loadAll(plugins: Collection<GamePlugin>) {
        checkThread()
        val indexed = plugins.associateBy { it.descriptor.id }
        require(indexed.size == plugins.size) { "Duplicate plugin" }
        loadBatch(plugins.map { it.descriptor }, { indexed.getValue(it.id) })
    }

    /**
     * 只激活所选入口及其依赖；整批声明和基类校验完成前，不执行任何插件构造器。
     *
     * 基类检查只约束扩展契约，同进程插件仍拥有宿主权限。构造失败会回滚已加载插件。
     * @param declarations 已读取的全部候选声明
     * @param selectedIds 用户选择的插件 ID
     * @param loader 平台为这些插件提供的类加载器
     * @throws IllegalArgumentException 声明、基类或实际贡献不匹配
     * @throws IllegalStateException 依赖缺失、循环或宿主状态不允许加载
     */
    fun loadDeclared(declarations: Collection<PluginDeclaration>, selectedIds: Set<String>, loader: ClassLoader) {
        checkThread()
        val catalog = declarations.associateBy { it.descriptor.id }
        require(catalog.size == declarations.size) { "Duplicate plugin declaration" }
        val selected = linkedSetOf<String>()
        fun include(id: String) {
            if (id in loaded || !selected.add(id)) return
            val declaration = catalog[id] ?: error("Missing plugin declaration: $id")
            declaration.descriptor.requires.forEach(::include)
        }
        selectedIds.forEach(::include)
        val order = ordered(selected.map { catalog.getValue(it).descriptor })
        // initialize=false 保证类型检查不会触发静态代码；全部通过后才允许实例化。
        val constructors = order.associate { descriptor ->
            val type = Class.forName(catalog.getValue(descriptor.id).entryPoint, false, loader)
            require(BaseGamePlugin::class.java.isAssignableFrom(type) &&
                Modifier.isPublic(type.modifiers) && !Modifier.isAbstract(type.modifiers)) {
                "Plugin must extend ${BaseGamePlugin::class.java.name}: ${descriptor.id}"
            }
            descriptor.id to type.asSubclass(BaseGamePlugin::class.java).getConstructor()
        }
        loadBatch(order, { constructors.getValue(it.id).newInstance() }) { descriptor, scope ->
            val declaration = catalog.getValue(descriptor.id)
            require(scope.uis.keys == declaration.uiIds && scope.protocols.keys == declaration.protocolIds) {
                "Plugin contributions differ from declaration: ${descriptor.id}"
            }
        }
    }

    private fun ordered(descriptors: Collection<PluginDescriptor>): List<PluginDescriptor> {
        checkThread()
        check(!loading) { "Recursive plugin loading" }
        val pending = linkedMapOf<String, PluginDescriptor>()
        descriptors.forEach { supplied ->
            val descriptor = supplied.copy(requires = java.util.Collections.unmodifiableSet(supplied.requires.toSet()))
            require(descriptor.apiVersion == 1) { "Unsupported plugin API ${descriptor.apiVersion}: ${descriptor.id}" }
            require(descriptor.id !in loaded && pending.put(descriptor.id, descriptor) == null) { "Duplicate plugin: ${descriptor.id}" }
        }
        val order = mutableListOf<PluginDescriptor>()
        val available = loaded.keys.toMutableSet()
        while (pending.isNotEmpty()) {
            val next = pending.values.firstOrNull { available.containsAll(it.requires) }
                ?: error("Missing or cyclic plugin dependencies: ${pending.keys}")
            pending.remove(next.id); available.add(next.id); order.add(next)
        }
        return order
    }

    private fun loadBatch(
        descriptors: Collection<PluginDescriptor>,
        instantiate: (PluginDescriptor) -> GamePlugin,
        verify: (PluginDescriptor, Scope) -> Unit = { _, _ -> },
    ) {
        val order = ordered(descriptors)
        loading = true
        val added = mutableListOf<String>()
        try {
            order.forEach { descriptor ->
                val plugin = instantiate(descriptor)
                val scope = Scope(plugin, descriptor)
                try {
                    require(plugin.descriptor == descriptor) { "Plugin descriptor differs from declaration: ${descriptor.id}" }
                    var accepting = true
                    val context = object : PluginContext {
                        override val services = this@PluginManager.services
                        private fun verify() { checkThread(); check(accepting) { "Contributions may only be registered during load" } }
                        override fun registerUi(factory: GameUiFactory) {
                            verify(); require(factory.id.isNotBlank() && factory.id !in uiIds() && factory.id !in scope.uis) { "Duplicate or empty UI ID: ${factory.id}" }
                            scope.uis[factory.id] = factory
                        }
                        override fun registerProtocol(factory: GameProtocolFactory) {
                            verify(); require(factory.id.isNotBlank() && factory.id !in protocolIds() && factory.id !in scope.protocols) { "Duplicate or empty protocol ID: ${factory.id}" }
                            scope.protocols[factory.id] = factory
                        }
                        override fun registerSettings(settings: PluginSettings) {
                            verify()
                            val values = settings.snapshot()
                            require(values.isNotEmpty() && values.all { it.id.startsWith(descriptor.id + ".") }) { "Setting IDs must belong to ${descriptor.id}" }
                            val ids = (loaded.values.flatMap { it.settings }.flatMap { it.snapshot() } + scope.settings.flatMap { it.snapshot() } + values).map { it.id }
                            require(ids.size == ids.toSet().size) { "Duplicate setting ID" }
                            scope.settings.add(settings)
                        }
                    }
                    try { plugin.load(context) } finally { accepting = false }
                    // 插件代码不得改变已校验身份；注册及依赖关系始终使用宿主持有的快照。
                    require(plugin.descriptor == descriptor) { "Plugin descriptor changed during load: ${descriptor.id}" }
                    verify(descriptor, scope)
                    loaded[descriptor.id] = scope
                    added.add(descriptor.id)
                } catch (failure: Throwable) {
                    try { plugin.close() } catch (closeFailure: Throwable) { failure.addSuppressed(closeFailure) }
                    throw failure
                }
            }
        } catch (failure: Throwable) {
            added.asReversed().forEach { id ->
                try { loaded.remove(id)!!.plugin.close() } catch (closeFailure: Throwable) { failure.addSuppressed(closeFailure) }
            }
            throw failure
        } finally { loading = false }
    }

    fun createUi(id: String): GameUi {
        checkReady()
        val scope = loaded.values.singleOrNull { id in it.uis } ?: error("Unknown UI: $id")
        // 工厂可调用宿主代码，必须在进入工厂前取得租约，禁止重入卸载。
        scope.leases++
        val value = try { scope.uis.getValue(id).create() } catch (failure: Throwable) { scope.leases--; throw failure }
        return object : GameUi by value {
            private var released = false
            override fun close() {
                if (released) return
                checkThread()
                released = true
                try { value.close() } finally { scope.leases-- }
            }
        }
    }

    fun createProtocol(id: String): GameProtocol {
        checkReady()
        val scope = loaded.values.singleOrNull { id in it.protocols } ?: error("Unknown protocol: $id")
        scope.leases++
        val value = try { scope.protocols.getValue(id).create(services) } catch (failure: Throwable) { scope.leases--; throw failure }
        return object : GameProtocol by value {
            private var released = false
            override fun close() {
                if (released) return
                checkThread()
                released = true
                try { value.close() } finally { scope.leases-- }
            }
        }
    }

    fun unload(id: String) {
        checkThread(); check(!loading)
        val scope = loaded[id] ?: error("Unknown plugin: $id")
        check(scope.leases == 0) { "Plugin is in use: $id" }
        check(loaded.values.none { id in it.descriptor.requires }) { "Plugin has dependents: $id" }
        loaded.remove(id)
        scope.plugin.close()
    }

    override fun close() {
        if (closed) return
        checkThread(); check(!loading)
        check(loaded.values.all { it.leases == 0 }) { "Close active UI and protocol before plugins" }
        closed = true
        var failure: Throwable? = null
        loaded.values.toList().asReversed().forEach {
            try { it.plugin.close() } catch (error: Throwable) { val previous = failure; if (previous == null) failure = error else previous.addSuppressed(error) }
        }
        loaded.clear()
        failure?.let { throw it }
    }

    private fun checkThread() { check(!closed) { "Plugin manager is closed" }; check(Thread.currentThread() === thread) { "Plugin operation must run on the host thread" } }
    private fun checkReady() { checkThread(); check(!loading) { "Plugin contributions are available after the entire batch loads" } }
}
