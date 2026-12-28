package kim.der.relaycn.rwframework

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class GameRendererTest {
    @Test
    fun disabledHostNeedsNoPlatformService() {
        val renderer: GameRenderer = object : GameRenderer.Disabled {}
        assertTrue(renderer is GameRenderer.Disabled)
    }

    @Test
    fun backendIsAvailableOnlyForBackendHosts() {
        assertEquals(RenderBackend::class.java, GameRenderer.WithBackend::class.java.getMethod("getBackend").returnType)
        assertThrows(NoSuchMethodException::class.java) { GameRenderer.Disabled::class.java.getMethod("getBackend") }
    }
}
