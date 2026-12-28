package kim.der.relaycn.rwframework.plugin

import kim.der.relaycn.rwframework.ui.*
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

class PluginManagerTest {
    private val services = PluginServices(emptyMap())
    private class TestPlugin(override val descriptor: PluginDescriptor, val loadAction: (PluginContext) -> Unit = {}) : GamePlugin {
        var loads = 0
        var closes = 0
        override fun load(context: PluginContext) { loads++; loadAction(context) }
        override fun close() { closes++ }
    }
    private class TestUi : GameUi {
        var closes = 0
        override fun attach(client: GameClient, host: UiHost) {}
        override fun resize(width: Int, height: Int) {}
        override fun render(deltaSeconds: Float) {}
        override fun input(event: UiInput) = false
        override fun onSnapshot(snapshot: GameSnapshot) {}
        override fun onEvent(event: GameEvent) {}
        override fun pause() {}
        override fun resume() {}
        override fun close() { closes++ }
    }
    @Test
    @DisplayName("加载前排序依赖并拒绝缺失的依赖")
    fun resolvesDependenciesBeforeLoading() {
        val order = mutableListOf<String>()
        val first = TestPlugin(PluginDescriptor("first", "1")) { order.add("first") }
        val second = TestPlugin(PluginDescriptor("second", "1", requires = setOf("first"))) { order.add("second") }
        PluginManager(services).use { manager ->
            manager.loadAll(listOf(second, first))
            assertEquals(listOf("first", "second"), order)
            assertThrows(IllegalStateException::class.java) { manager.unload("first") }
            manager.unload("second"); manager.unload("first")
        }
        val orphan = TestPlugin(PluginDescriptor("orphan", "1", requires = setOf("absent")))
        assertThrows(IllegalStateException::class.java) { PluginManager(services).loadAll(listOf(orphan)) }
        assertEquals(0, orphan.loads)
    }
    @Test
    @DisplayName("仅回滚本批次加载失败的插件")
    fun rollsBackOnlyFailedBatch() {
        val stable = TestPlugin(PluginDescriptor("stable", "1"))
        val added = TestPlugin(PluginDescriptor("added", "1"))
        val bad = TestPlugin(PluginDescriptor("bad", "1", requires = setOf("added"))) { error("activation failed") }
        PluginManager(services).use { manager ->
            manager.loadAll(listOf(stable))
            assertThrows(IllegalStateException::class.java) { manager.loadAll(listOf(added, bad)) }
            assertEquals(listOf(stable.descriptor), manager.plugins())
            assertEquals(0, stable.closes)
            assertEquals(1, added.closes)
            assertEquals(1, bad.closes)
        }
    }
    @Test
    @DisplayName("拒绝重复界面注册并保护使用中的界面")
    fun rejectsDuplicateUiAndProtectsActiveLease() {
        val ui = TestUi()
        fun factory() = object : GameUiFactory { override val id = "classic"; override fun create() = ui }
        val plugin = TestPlugin(PluginDescriptor("classic-ui", "1")) { it.registerUi(factory()) }
        val duplicate = TestPlugin(PluginDescriptor("duplicate", "1")) { it.registerUi(factory()) }
        PluginManager(services).use { manager ->
            manager.loadAll(listOf(plugin))
            assertThrows(IllegalArgumentException::class.java) { manager.loadAll(listOf(duplicate)) }
            assertEquals(setOf("classic"), manager.uiIds())
            val leased = manager.createUi("classic")
            assertThrows(IllegalStateException::class.java) { manager.unload("classic-ui") }
            assertThrows(IllegalStateException::class.java) { manager.close() }
            leased.close(); leased.close()
            assertEquals(1, ui.closes)
            manager.unload("classic-ui")
            assertTrue(manager.uiIds().isEmpty())
        }
    }
    @Test
    @DisplayName("拒绝不兼容的接口版本和跨线程调用")
    fun rejectsIncompatibleApiAndCrossThreadAccess() {
        PluginManager(services).use { manager ->
            assertThrows(IllegalArgumentException::class.java) { manager.loadAll(listOf(TestPlugin(PluginDescriptor("future", "1", 2)))) }
            var failure: Throwable? = null
            Thread { try { manager.plugins() } catch (error: Throwable) { failure = error } }.apply { start(); join() }
            assertTrue(failure is IllegalStateException)
        }
    }
    @Test
    @DisplayName("拒绝跨插件重复注册设置标识")
    fun rejectsDuplicateSettingIds() {
        fun plugin(id: String) = TestPlugin(PluginDescriptor(id, "1")) { context ->
            context.registerSettings(object : PluginSettings {
                override fun snapshot() = listOf(GameSetting("foo.bar.option", "选项", "true", SettingKind.BOOLEAN))
                override fun prepare(values: Map<String, String>) = error("unused")
            })
        }
        PluginManager(services).use { manager ->
            manager.loadAll(listOf(plugin("foo")))
            val duplicate = plugin("foo.bar")
            assertThrows(IllegalArgumentException::class.java) { manager.loadAll(listOf(duplicate)) }
            assertEquals(listOf("foo"), manager.plugins().map { it.id })
            assertEquals(1, duplicate.closes)
        }
    }

    @Test
    @DisplayName("激活批次完成前隔离尚未提交的插件贡献")
    fun isolatesPendingContributions() {
        val ui = TestUi()
        val first = TestPlugin(PluginDescriptor("first", "1")) { context ->
            context.registerUi(object : GameUiFactory { override val id = "ui"; override fun create() = ui })
        }
        PluginManager(services).use { manager ->
            val second = TestPlugin(PluginDescriptor("second", "1")) { manager.createUi("ui") }
            assertThrows(IllegalStateException::class.java) { manager.loadAll(listOf(first, second)) }
            assertTrue(manager.plugins().isEmpty())
            assertEquals(1, first.closes)
            assertEquals(0, ui.closes)
        }
    }

    @Test
    @DisplayName("创建界面期间持有租约并在工厂失败时释放")
    fun releasesLeaseOnFactoryFailure() {
        PluginManager(services).use { manager ->
            val plugin = TestPlugin(PluginDescriptor("first", "1")) { context ->
                context.registerUi(object : GameUiFactory {
                    override val id = "ui"
                    override fun create(): GameUi { manager.unload("first"); return TestUi() }
                })
            }
            manager.loadAll(listOf(plugin))
            assertThrows(IllegalStateException::class.java) { manager.createUi("ui") }
            assertEquals(0, plugin.closes)
            manager.unload("first")
            assertEquals(1, plugin.closes)
        }
    }
}
