package kim.der.relaycn.rwframework

import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class GameRendererTest {
    @Test
    fun disabledHostNeedsNoPlatformService() {
        val renderer: GameRenderer = object : GameRenderer.Disabled {}
        assertNull(renderer.backend)
    }
}
