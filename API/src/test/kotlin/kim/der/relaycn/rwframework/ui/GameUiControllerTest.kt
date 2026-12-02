package kim.der.relaycn.rwframework.ui

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import java.util.ArrayDeque

class GameUiControllerTest {
    @Test fun `replace preserves client and drops queued old events`() {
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

    @Test fun `paused state carries into replacement`() {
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

    @Test fun `failed attach is closed and leaves no active subscription`() {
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

    @Test fun `resize failure closes old and new views without losing next replacement`() {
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

    @Test fun `old close failure still releases the incoming UI`() {
        val controller = GameUiController(Client(), Host())
        val first = object : Ui() { override fun close() { super.close(); error("close failed") } }
        controller.replace(first)
        val incoming = Ui()
        assertThrows(IllegalStateException::class.java) { controller.replace(incoming) }
        assertEquals(1, first.closed)
        assertEquals(1, incoming.closed)
        controller.close()
    }

    private class Client : GameClient {
        var listener: GameListener? = null
        var subscriptions = 0
        var unsubscriptions = 0
        override fun snapshot() = GameSnapshot(phase = GamePhase.ROOM)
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
