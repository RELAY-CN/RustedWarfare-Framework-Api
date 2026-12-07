package kim.der.relaycn.rwframework.ui

import kim.der.relaycn.rwframework.plugin.PluginGameClient
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

/** 验证内容能力声明和包装后的真实宿主调用。 */
class GameContentTest {
    @Test
    @DisplayName("只有对局命令的客户端不宣称内容能力且明确拒绝请求")
    fun rejectsUnsupportedCommandClient() {
        val client = PluginGameClient(CommandClient(), Host(), emptyList()) {}
        assertTrue(client.content().capabilities.isEmpty())
        var result: GameContentResult? = null
        client.request(GameContentRequest.RefreshServers) { result = it }
        assertTrue(result is GameContentResult.Rejected)
        client.close()
    }

    @Test
    @DisplayName("包装转发真实请求、拒绝未声明能力且关闭后不调用宿主")
    fun forwardsDeclaredRequestsOnly() {
        val delegate = ContentClient()
        val client = PluginGameClient(delegate, Host(), emptyList()) {}
        assertSame(delegate.state, client.content())
        var result: GameContentResult? = null
        client.request(GameContentRequest.RefreshServers) { result = it }
        assertEquals(GameContentResult.Success, result)
        assertEquals(listOf(GameContentRequest.RefreshServers), delegate.requests)
        client.request(GameContentRequest.DeleteSave("save")) { result = it }
        assertTrue(result is GameContentResult.Rejected)
        assertEquals(1, delegate.requests.size)
        client.close()
        client.request(GameContentRequest.RefreshServers) { result = it }
        assertTrue(result is GameContentResult.Rejected)
        assertEquals(1, delegate.requests.size)
    }

    private open class CommandClient : GameClient {
        override fun snapshot() = GameSnapshot()
        override fun subscribe(listener: GameListener) = Subscription {}
        override fun submit(command: GameCommand, completion: (CommandResult) -> Unit) = error("Unexpected command")
    }

    private class ContentClient : CommandClient(), GameContent {
        val state = GameContentSnapshot(capabilities = setOf(GameContentCapability.SERVER_DIRECTORY))
        val requests = mutableListOf<GameContentRequest>()
        override fun content() = state
        override fun request(request: GameContentRequest, completion: (GameContentResult) -> Unit) {
            requests.add(request)
            completion(GameContentResult.Success)
        }
    }

    private class Host : UiHost {
        override val width = 1280
        override val height = 720
        override val density = 1f
        override fun post(action: Runnable) = action.run()
        override fun requestTextInput(title: String, initialText: String, completed: (String?) -> Unit) = Unit
        override fun requestExit() = Unit
    }
}
