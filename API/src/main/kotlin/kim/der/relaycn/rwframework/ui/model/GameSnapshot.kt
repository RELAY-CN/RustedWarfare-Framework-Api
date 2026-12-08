package kim.der.relaycn.rwframework.ui

/**
 * 供展示层读取的业务状态，集合须与引擎的可变集合分离。
 *
 * @property phase 当前业务阶段，用于导航和操作可用性判断
 * @property playerName 当前本地玩家的显示名
 * @property room 当前房间状态；没有可展示的房间时为 null
 * @property maps 宿主公布的可选择地图
 * @property settings 原生及插件提供的当前设置
 * @property canResume 当前是否存在可以继续的游戏，不能仅由 phase 推导
 */
data class GameSnapshot(
    val phase: GamePhase = GamePhase.MENU,
    val playerName: String = "Player",
    val room: RoomSnapshot? = null,
    val maps: List<GameMap> = emptyList(),
    val settings: List<GameSetting> = emptyList(),
    val canResume: Boolean = false
)
