package kim.der.relaycn.rwframework.ui

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

/** 验证不同展示层共用的导航和能力门禁。 */
class GameNavigationTest {
    @Test
    @DisplayName("同阶段快照保持浏览页而真实阶段切换重置历史")
    fun preservesPageUntilPhaseChanges() {
        val navigation = GameNavigation()
        navigation.synchronize(GameSnapshot())
        navigation.open(GamePage.SETTINGS)
        navigation.open(GamePage.AUDIO)
        navigation.synchronize(GameSnapshot(playerName = "changed"))
        assertEquals(GamePage.AUDIO, navigation.page)
        assertTrue(navigation.back())
        assertEquals(GamePage.SETTINGS, navigation.page)
        navigation.synchronize(GameSnapshot(phase = GamePhase.ROOM))
        assertEquals(GamePage.ROOM, navigation.page)
        navigation.synchronize(GameSnapshot(phase = GamePhase.PAUSED, canResume = true))
        assertEquals(GamePage.PAUSE, navigation.page)
        assertFalse(navigation.back())
        navigation.synchronize(GameSnapshot())
        assertEquals(GamePage.MAIN_MENU, navigation.page)
        assertFalse(navigation.back())
    }

    @Test
    @DisplayName("空目录仍可访问，缺少能力明确报告不可用")
    fun distinguishesEmptyFromUnsupported() {
        val navigation = GameNavigation()
        val state = GameSnapshot()
        assertNotNull(navigation.unavailableReason(GamePage.SAVES, state, null))
        val content = GameContentSnapshot(capabilities = setOf(GameContentCapability.SAVES))
        assertNull(navigation.unavailableReason(GamePage.SAVES, state, content))
        assertNotNull(navigation.unavailableReason(GamePage.REPLAYS, state, content))
        assertNotNull(navigation.unavailableReason(GamePage.ROOM, state, content))
        assertNull(navigation.unavailableReason(GamePage.SETTINGS, state, null))
    }

    @Test
    @DisplayName("房间地图选择返回房间而非静态父页面")
    fun returnsToActualOrigin() {
        val navigation = GameNavigation(GamePage.ROOM)
        navigation.open(GamePage.MAPS)
        navigation.open(GamePage.MAPS)
        assertTrue(navigation.back())
        assertEquals(GamePage.ROOM, navigation.page)
    }
}
