package kim.der.relaycn.rwframework.plugin

import kim.der.relaycn.rwframework.protocol.GameProtocol
import kim.der.relaycn.rwframework.protocol.GameProtocolFactory
import kim.der.relaycn.rwframework.ui.GameUi
import kim.der.relaycn.rwframework.ui.GameUiFactory
import kim.der.relaycn.rwframework.ui.GameClient
import kim.der.relaycn.rwframework.ui.GameContent
import kim.der.relaycn.rwframework.ui.UiHost
import java.lang.reflect.Modifier

/** 注册、依赖与使用租约共用同一事实源，禁止卸载仍在使用的插件。
 *
 * 操作固定在构造线程执行；UI、协议和设置客户端的租约须先释放，才能卸载插件或关闭管理器。
 */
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

    /**
     * 读取已加载插件的描述符快照。
     *
     * @return 按加载顺序排列的描述符列表
     * @throws IllegalStateException 管理器已关闭或调用线程不是构造线程
     */
    fun plugins(): List<PluginDescriptor> { checkThread(); return loaded.values.map { it.descriptor } }
    /**
     * 读取当前已加载插件注册的 UI ID。
     *
     * @return 与管理器注册表分离的 ID 集合
     * @throws IllegalStateException 管理器已关闭或调用线程不是构造线程
     */
    fun uiIds(): Set<String> { checkThread(); return loaded.values.flatMap { it.uis.keys }.toSet() }
    /**
     * 读取当前已加载插件注册的协议 ID。
     *
     * @return 与管理器注册表分离的 ID 集合
     * @throws IllegalStateException 管理器已关闭或调用线程不是构造线程
     */
    fun protocolIds(): Set<String> { checkThread(); return loaded.values.flatMap { it.protocols.keys }.toSet() }
    /**
     * 查询唯一声明为 preferred 的协议。
     *
     * @return 优先协议 ID；无候选时为 null
     * @throws IllegalStateException 多个候选、管理器已关闭或调用线程不符
     */
    fun preferredProtocol(): String? {
        checkThread()
        val candidates = loaded.values.flatMap { it.protocols.values }.filter { it.preferred }
        check(candidates.size <= 1) { "Select a protocol explicitly: ${candidates.map { it.id }}" }
        return candidates.singleOrNull()?.id
    }
    /**
     * 给客户端附加已加载插件的设置贡献，并取得这些插件的使用租约。
     *
     * @param client 被包装的业务客户端
     * @param host 用于设置交互的宿主
     * @return 需在构造线程关闭的包装客户端，关闭时释放贡献租约
     * @throws IllegalStateException 管理器关闭、正在加载或调用线程不符
     */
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

    /**
     * 按依赖顺序加载已有插件实例，失败时逆序关闭本批已加载实例。
     *
     * @param plugins 本批实例，描述符 ID 必须互不重复
     * @throws IllegalArgumentException ID 重复、API 版本不支持或贡献无效
     * @throws IllegalStateException 依赖缺失、依赖循环或调用状态不允许加载
     */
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
        val order = ordered(PluginDeclaration.dependencyOrder(declarations, selectedIds, loaded.keys).map { it.descriptor })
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

    /**
     * 创建 UI 并持有所属插件租约，防止使用期间插件被卸载。
     *
     * @param id 已登记的 UI ID
     * @return 关闭时释放租约的界面，调用方须在构造线程关闭
     * @throws IllegalStateException ID 不存在、正在加载、管理器关闭或调用线程不符
     */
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

    /**
     * 创建协议并持有所属插件租约，工厂失败时归还租约。协议实现的 [GameContent] 能力随租约传递。
     *
     * @param id 已登记的协议 ID
     * @return 关闭时释放租约的协议，调用方须在构造线程关闭
     * @throws IllegalStateException ID 不存在、正在加载、管理器关闭或调用线程不符
     */
    fun createProtocol(id: String): GameProtocol {
        checkReady()
        val scope = loaded.values.singleOrNull { id in it.protocols } ?: error("Unknown protocol: $id")
        scope.leases++
        val value = try { scope.protocols.getValue(id).create(services) } catch (failure: Throwable) { scope.leases--; throw failure }
        open class ProtocolLease : GameProtocol by value {
            private var released = false
            override fun close() {
                if (released) return
                checkThread()
                released = true
                try { value.close() } finally { scope.leases-- }
            }
        }
        // 装饰客户端通过接口判断内容能力，保留协议自身声明的能力和阶段限制。
        return if (value is GameContent) {
            object : ProtocolLease(), GameContent by value {}
        } else {
            ProtocolLease()
        }
    }

    /**
     * 移除并关闭单个插件；关闭回调失败也不会恢复已移除的注册。
     *
     * @param id 已加载插件的 ID
     * @throws IllegalStateException 插件仍被使用或依赖、ID 不存在，或调用状态不合法
     */
    fun unload(id: String) {
        checkThread(); check(!loading)
        val scope = loaded[id] ?: error("Unknown plugin: $id")
        check(scope.leases == 0) { "Plugin is in use: $id" }
        check(loaded.values.none { id in it.descriptor.requires }) { "Plugin has dependents: $id" }
        loaded.remove(id)
        scope.plugin.close()
    }

    /**
     * 逆序关闭全部插件并清空注册；后续重复关闭为空操作。
     *
     * 关闭回调失败仍继续清理其余插件，首个异常向上传递，其余以 suppressed 附加。
     *
     * @throws IllegalStateException 仍有活跃租约、正在加载或调用线程不符
     */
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
