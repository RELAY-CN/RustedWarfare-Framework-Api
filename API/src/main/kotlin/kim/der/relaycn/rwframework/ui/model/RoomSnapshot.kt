package kim.der.relaycn.rwframework.ui

/**
 * 用于房间界面显示和操作提示的状态快照。
 *
 * @property localIsHost 本地玩家是否为房主
 * @property options 当前生效的房间选项
 * @property players 当前玩家列表，不应引用引擎内部可变列表
 * @property canStart 当前是否满足宿主的开始条件；实际提交仍需重新校验
 */
data class RoomSnapshot(
    val localIsHost: Boolean,
    val options: RoomOptions,
    val players: List<PlayerSnapshot>,
    val canStart: Boolean
)
