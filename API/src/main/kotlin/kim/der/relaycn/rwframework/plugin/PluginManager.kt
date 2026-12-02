package kim.der.relaycn.rwframework.plugin

import kim.der.relaycn.rwframework.protocol.GameProtocol
import kim.der.relaycn.rwframework.protocol.GameProtocolFactory
import kim.der.relaycn.rwframework.ui.GameUi
import kim.der.relaycn.rwframework.ui.GameUiFactory
import kim.der.relaycn.rwframework.ui.GameClient
import kim.der.relaycn.rwframework.ui.UiHost

/** 注册、依赖与使用租约共用同一事实源，禁止卸载仍在使用的插件。 */
class PluginManager(private val services: PluginServices) : AutoCloseable {
    private class Scope(val plugin: GamePlugin) {
        val uis = linkedMapOf<String, GameUiFactory>()
        val protocols = linkedMapOf<String, GameProtocolFactory>()
        val settings = mutableListOf<PluginSettings>()
        var leases = 0
    }
    private val thread = Thread.currentThread()
    private val loaded = linkedMapOf<String, Scope>()
    private var closed = false
    private var loading = false

    fun plugins(): List<PluginDescriptor> { checkThread(); return loaded.values.map { it.plugin.descriptor } }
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
        check(!loading) { "Recursive plugin loading" }
        val pending = linkedMapOf<String, GamePlugin>()
        plugins.forEach {
            val descriptor = it.descriptor
            require(descriptor.apiVersion == 1) { "Unsupported plugin API ${descriptor.apiVersion}: ${descriptor.id}" }
            require(descriptor.id !in loaded && pending.put(descriptor.id, it) == null) { "Duplicate plugin: ${descriptor.id}" }
        }
        val order = mutableListOf<GamePlugin>()
        val available = loaded.keys.toMutableSet()
        while (pending.isNotEmpty()) {
            val next = pending.values.firstOrNull { available.containsAll(it.descriptor.requires) }
                ?: error("Missing or cyclic plugin dependencies: ${pending.keys}")
            pending.remove(next.descriptor.id); available.add(next.descriptor.id); order.add(next)
        }
        loading = true
        val added = mutableListOf<String>()
        try {
            order.forEach { plugin ->
                val scope = Scope(plugin)
                try {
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
                            require(values.isNotEmpty() && values.all { it.id.startsWith(plugin.descriptor.id + ".") }) { "Setting IDs must belong to ${plugin.descriptor.id}" }
                            val ids = (loaded.values.flatMap { it.settings }.flatMap { it.snapshot() } + scope.settings.flatMap { it.snapshot() } + values).map { it.id }
                            require(ids.size == ids.toSet().size) { "Duplicate setting ID" }
                            scope.settings.add(settings)
                        }
                    }
                    try { plugin.load(context) } finally { accepting = false }
                    loaded[plugin.descriptor.id] = scope
                    added.add(plugin.descriptor.id)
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
        check(loaded.values.none { id in it.plugin.descriptor.requires }) { "Plugin has dependents: $id" }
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
