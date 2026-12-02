package kim.der.relaycn.rwframework.plugin

import kim.der.relaycn.rwframework.ui.*
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class PluginGameClientTest {
    private class Host : UiHost {
        override val width = 800
        override val height = 600
        override val density = 1f
        override fun post(action: Runnable) = action.run()
        override fun requestTextInput(title: String, initialText: String, completed: (String?) -> Unit) {}
        override fun requestExit() {}
    }
    private class Client : GameClient, GameSettings {
        var failCommit = false
        var volume = "1"
        var listener: GameListener? = null
        override fun snapshot() = GameSnapshot(settings = listOf(GameSetting("volume", "音量", "1", SettingKind.NUMBER)))
        override fun subscribe(listener: GameListener): Subscription { this.listener = listener; return Subscription { this.listener = null } }
        override fun submit(command: GameCommand, completion: (CommandResult) -> Unit) = error("Settings must not use an asynchronous command")
        override fun prepareSettings(values: Map<String, String>): SettingsTransaction {
            val previous = volume
            return object : SettingsTransaction {
                override fun commit() { volume = values.getValue("volume"); check(!failCommit) { "disk full" } }
                override fun rollback() { volume = previous }
            }
        }
    }
    private class Settings : PluginSettings {
        var enabled = false
        var failCommit = false
        var failClose = false
        var closes = 0
        override fun snapshot() = listOf(GameSetting("better.legacy", "兼容老版原版游戏", enabled.toString(), SettingKind.BOOLEAN))
        override fun prepare(values: Map<String, String>): SettingsTransaction {
            val value = values.getValue("better.legacy")
            require(value == "true" || value == "false")
            val previous = enabled
            return object : SettingsTransaction {
                override fun commit() { enabled = value.toBoolean(); check(!failCommit) { "save failed" } }
                override fun rollback() { enabled = previous }
                override fun close() { closes++; check(!failClose) { "cleanup failed" } }
            }
        }
    }
    @Test fun `merges settings and rolls back all values when a commit fails`() {
        val base = Client()
        val settings = Settings()
        val client = PluginGameClient(base, Host(), listOf(settings)) {}
        assertEquals(listOf("volume", "better.legacy"), client.snapshot().settings.map { it.id })
        var result: CommandResult? = null
        client.submit(GameCommand.ApplySettings(mapOf("better.legacy" to "true", "volume" to "0.5"))) { result = it }
        assertEquals(CommandResult.Success, result)
        assertTrue(settings.enabled)
        assertEquals("0.5", base.volume)
        base.failCommit = true
        client.submit(GameCommand.ApplySettings(mapOf("better.legacy" to "false", "volume" to "0.1"))) { result = it }
        assertTrue(settings.enabled)
        assertEquals("0.5", base.volume)
        assertEquals(CommandResult.Rejected("disk full"), result)
        assertEquals(2, settings.closes)
        client.close()
    }

    @Test fun `queued old events never reach a replacement subscriber and close cancels queued save`() {
        val queue = java.util.ArrayDeque<Runnable>()
        val host = object : UiHost by Host() { override fun post(action: Runnable) { queue.add(action) } }
        val base = Client()
        val settings = Settings()
        var released = 0
        val client = PluginGameClient(base, host, listOf(settings)) { released++ }
        val first = client.subscribe(object : GameListener {
            override fun onSnapshot(snapshot: GameSnapshot) {}
            override fun onEvent(event: GameEvent) = fail<Unit>("old subscription must be detached")
        })
        base.listener!!.onEvent(GameEvent.Error("stale"))
        first.close()
        client.subscribe(object : GameListener {
            override fun onSnapshot(snapshot: GameSnapshot) {}
            override fun onEvent(event: GameEvent) = fail<Unit>("new subscription must not receive stale events")
        })
        var callbacks = 0
        client.submit(GameCommand.ApplySettings(mapOf("better.legacy" to "true"))) { callbacks++; assertTrue(it is CommandResult.Rejected) }
        client.close()
        while (queue.isNotEmpty()) queue.removeFirst().run()
        assertEquals(1, callbacks)
        assertEquals(1, released)
        assertFalse(settings.enabled)
    }

    @Test fun `observer failure cannot consume a successful save callback`() {
        val client = PluginGameClient(Client(), Host(), listOf(Settings())) {}
        client.subscribe(object : GameListener {
            override fun onSnapshot(snapshot: GameSnapshot) = error("observer failed")
            override fun onEvent(event: GameEvent) {}
        })
        var callbacks = 0
        assertThrows(IllegalStateException::class.java) {
            client.submit(GameCommand.ApplySettings(mapOf("better.legacy" to "true"))) { callbacks++; assertEquals(CommandResult.Success, it) }
        }
        assertEquals(1, callbacks)
        client.close()
    }
    @Test fun `rejects invalid settings before mutation and rolls back partially failed commit`() {
        val settings = Settings()
        PluginGameClient(Client(), Host(), listOf(settings)) {}.use { client ->
            client.submit(GameCommand.ApplySettings(mapOf("better.legacy" to "invalid"))) { assertTrue(it is CommandResult.Rejected) }
            assertFalse(settings.enabled)
            assertEquals(0, settings.closes)
            settings.failCommit = true
            client.submit(GameCommand.ApplySettings(mapOf("better.legacy" to "true"))) { assertTrue(it is CommandResult.Rejected) }
            assertFalse(settings.enabled)
            assertEquals(1, settings.closes)
        }
    }
    @Test fun `settings lease prevents unloading provider until client closes`() {
        val settings = Settings()
        val plugin = object : GamePlugin {
            override val descriptor = PluginDescriptor("better", "1")
            override fun load(context: PluginContext) = context.registerSettings(settings)
        }
        PluginManager(PluginServices(emptyMap())).use { manager ->
            manager.loadAll(listOf(plugin))
            val client = manager.decorateClient(Client(), Host())
            assertThrows(IllegalStateException::class.java) { manager.unload("better") }
            client.submit(GameCommand.ApplySettings(mapOf("better.legacy" to "true"))) { assertEquals(CommandResult.Success, it) }
            assertTrue(settings.enabled)
            client.close(); client.close()
            manager.unload("better")
        }
    }

    @Test fun `manager preserves native settings and wrong thread close can be retried`() {
        val settings = Settings()
        val plugin = object : GamePlugin {
            override val descriptor = PluginDescriptor("better", "1")
            override fun load(context: PluginContext) = context.registerSettings(settings)
        }
        PluginManager(PluginServices(emptyMap())).use { manager ->
            manager.loadAll(listOf(plugin))
            val base = Client()
            val client = manager.decorateClient(base, Host())
            client.submit(GameCommand.ApplySettings(mapOf("volume" to "0.5"))) { assertEquals(CommandResult.Success, it) }
            assertEquals("0.5", base.volume)
            var failure: Throwable? = null
            Thread { try { client.close() } catch (error: Throwable) { failure = error } }.apply { start(); join() }
            assertTrue(failure is IllegalStateException)
            client.close()
            assertNull(base.listener)
            manager.unload("better")
        }
    }

    @Test fun `cleanup failure reports saved state with a separate diagnostic`() {
        val settings = Settings().apply { failClose = true }
        val events = mutableListOf<GameEvent>()
        PluginGameClient(Client(), Host(), listOf(settings)) {}.use { client ->
            client.subscribe(object : GameListener {
                override fun onSnapshot(snapshot: GameSnapshot) {}
                override fun onEvent(event: GameEvent) { events.add(event) }
            })
            client.submit(GameCommand.ApplySettings(mapOf("better.legacy" to "true"))) { assertEquals(CommandResult.Success, it) }
            assertTrue(settings.enabled)
            assertEquals(1, events.size)
            assertTrue(events.single() is GameEvent.Notice)
        }
    }
}
