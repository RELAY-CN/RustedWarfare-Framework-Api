package kim.der.relaycn.rwframework.ui

data class GameSnapshot(
    val phase: GamePhase = GamePhase.MENU,
    val playerName: String = "Player",
    val room: RoomSnapshot? = null,
    val maps: List<GameMap> = emptyList(),
    val settings: List<GameSetting> = emptyList(),
    val canResume: Boolean = false
)
