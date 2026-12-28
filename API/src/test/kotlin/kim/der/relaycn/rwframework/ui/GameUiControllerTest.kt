package kim.der.relaycn.rwframework.ui

import kim.der.relaycn.rwframework.plugin.PluginGameClient
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import java.util.ArrayDeque

class GameUiControllerTest {
    @Test
    @DisplayName("更换界面时保留客户端并丢弃旧事件")
    fun preservesClientAndDropsStaleEvents() {
        val client = Client()
        val host = Host()
        val controller = GameUiController(client, host)
        val first = Ui()
        val second = Ui()
        controller.replace(first)
        client.listener!!.onEvent(GameEvent.Error("stale"))
        controller.replace(second)
        host.drain()
        assertEquals(1, first.closed)
        assertEquals(0, second.events.size)
        assertEquals(2, client.subscriptions)
        assertEquals(1, client.unsubscriptions)
        assertSame(client, second.client)
        assertEquals(GamePhase.ROOM, second.snapshots.single().phase)
        client.listener!!.onEvent(GameEvent.Chat(1, "player", "hello"))
        host.drain()
        assertEquals(1, second.events.size)
        controller.close()
        controller.close()
        assertEquals(1, second.closed)
        assertEquals(2, client.unsubscriptions)
    }

    @Test
    @DisplayName("更换界面时保留暂停状态")
    fun preservesPauseOnReplacement() {
        val controller = GameUiController(Client(), Host())
        controller.pause()
        val ui = Ui()
        controller.replace(ui)
        controller.render(0.1f)
        assertFalse(controller.input(UiInput.KeyDown(1)))
        assertEquals(1, ui.pauses)
        assertEquals(0, ui.renders)
        controller.resume()
        controller.render(0.1f)
        assertTrue(controller.input(UiInput.KeyDown(1)))
        assertEquals(1, ui.renders)
    }

    @Test
    @DisplayName("界面挂接失败后关闭界面且不建立订阅")
    fun closesFailedUiBeforeSubscription() {
        val client = Client()
        val controller = GameUiController(client, Host())
        val ui = object : Ui() {
            override fun attach(client: GameClient, host: UiHost) { error("attach failure") }
        }
        assertThrows(IllegalStateException::class.java) { controller.replace(ui) }
        assertEquals(1, ui.closed)
        assertEquals(0, client.subscriptions)
        controller.close()
        assertEquals(1, ui.closed)
    }

    @Test
    @DisplayName("调整尺寸失败后关闭新旧界面并允许再次替换")
    fun allowsReplacementAfterResizeFailure() {
        val controller = GameUiController(Client(), Host())
        val first = Ui()
        controller.replace(first)
        val broken = object : Ui() {
            override fun resize(width: Int, height: Int) { error("resize failure") }
        }
        assertThrows(IllegalStateException::class.java) { controller.replace(broken) }
        assertEquals(1, first.closed)
        assertEquals(1, broken.closed)
        val next = Ui()
        controller.replace(next)
        assertEquals(1, next.snapshots.size)
    }

    @Test
    @DisplayName("旧界面关闭失败时释放待挂接界面")
    fun closesIncomingUiOnPreviousCloseFailure() {
        val controller = GameUiController(Client(), Host())
        val first = object : Ui() { override fun close() { super.close(); error("close failed") } }
        controller.replace(first)
        val incoming = Ui()
        assertThrows(IllegalStateException::class.java) { controller.replace(incoming) }
        assertEquals(1, first.closed)
        assertEquals(1, incoming.closed)
        controller.close()
    }

    @Test
    @DisplayName("通过插件客户端在同一帧渲染开局和返回菜单的状态变化")
    fun rendersPhaseChangesInSameFrame() {
        val base = Client()
        val host = Host()
        val drawn = mutableListOf<GamePhase>()
        val ui = object : Ui() {
            override fun render(deltaSeconds: Float) { drawn.add(snapshots.last().phase) }
        }
        PluginGameClient(base, host, emptyList()) {}.use { client ->
            GameUiController(client, host).use { controller ->
                controller.replace(ui)
                for (phase in listOf(GamePhase.PLAYING, GamePhase.MENU)) {
                    base.phase = phase
                    base.listener!!.onSnapshot(base.snapshot())
                    controller.render(0.016f)
                    host.drain()
                }
                assertEquals(listOf(GamePhase.PLAYING, GamePhase.MENU), drawn)
                assertEquals(listOf(GamePhase.ROOM, GamePhase.PLAYING, GamePhase.MENU), ui.snapshots.map { it.phase })
            }
        }
    }

    @Test
    @DisplayName("宿主状态更新后忽略排队中的过期后台快照")
    fun ignoresStaleBackgroundSnapshot() {
        val client = Client()
        val host = Host()
        val ui = Ui()
        GameUiController(client, host).use { controller ->
            controller.replace(ui)
            client.phase = GamePhase.CONNECTING
            kotlin.concurrent.thread { client.listener!!.onSnapshot(client.snapshot()) }.join()
            assertEquals(GamePhase.ROOM, ui.snapshots.single().phase)
            client.phase = GamePhase.PLAYING
            client.listener!!.onSnapshot(client.snapshot())
            host.drain()
            assertEquals(listOf(GamePhase.ROOM, GamePhase.PLAYING), ui.snapshots.map { it.phase })
        }
    }

    private class Client : GameClient {
        var listener: GameListener? = null
        var subscriptions = 0
        var unsubscriptions = 0
        var phase = GamePhase.ROOM
        override fun snapshot() = GameSnapshot(phase = phase)
        override fun subscribe(listener: GameListener): Subscription {
            subscriptions++
            this.listener = listener
            return Subscription { unsubscriptions++; this.listener = null }
        }
        override fun submit(command: GameCommand, completion: (CommandResult) -> Unit) = error("UI lifecycle must not issue game commands")
    }
    private class Host : UiHost {
        override val width = 1280
        override val height = 720
        override val density = 1f
        val queue = ArrayDeque<Runnable>()
        override fun post(action: Runnable) { queue.add(action) }
        fun drain() { while (queue.isNotEmpty()) queue.removeFirst().run() }
        override fun requestTextInput(title: String, initialText: String, completed: (String?) -> Unit) = Unit
        override fun requestExit() = Unit
    }
    private open class Ui : GameUi {
        var client: GameClient? = null
        var closed = 0
        var pauses = 0
        var renders = 0
        val snapshots = mutableListOf<GameSnapshot>()
        val events = mutableListOf<GameEvent>()
        override fun attach(client: GameClient, host: UiHost) { this.client = client }
        override fun onSnapshot(snapshot: GameSnapshot) { snapshots.add(snapshot) }
        override fun onEvent(event: GameEvent) { events.add(event) }
        override fun resize(width: Int, height: Int) = Unit
        override fun render(deltaSeconds: Float) { renders++ }
        override fun input(event: UiInput) = true
        override fun pause() { pauses++ }
        override fun resume() = Unit
        override fun close() { closed++ }
    }
}
