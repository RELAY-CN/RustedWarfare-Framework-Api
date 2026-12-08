package kim.der.relaycn.rwframework.ui

/**
 * 业务客户端阶段，与 [GamePage] 的展示导航独立。
 */
enum class GamePhase {
    /** 未进入房间或对局的菜单阶段。 */
    MENU,
    /** 正在连接或等待入房握手。 */
    CONNECTING,
    /** 已进入房间，尚未进行当前对局。 */
    ROOM,
    /** 正在进行游戏。 */
    PLAYING,
    /** 游戏已暂停，可用操作仍以宿主快照为准。 */
    PAUSED,
    /** 客户端生命周期已结束。 */
    CLOSED
}
