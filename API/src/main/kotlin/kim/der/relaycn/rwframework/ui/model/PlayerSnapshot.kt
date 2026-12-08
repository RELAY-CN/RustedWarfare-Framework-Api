package kim.der.relaycn.rwframework.ui

/**
 * 房间内单个玩家的展示状态。
 *
 * @property id 宿主分配的玩家标识，管理命令应原样使用
 * @property name 玩家显示名
 * @property team 引擎使用的队伍编号，界面显示编号可能另作转换
 * @property local 是否为当前客户端的本地玩家
 * @property spectator 是否处于观战状态
 */
data class PlayerSnapshot(val id: Int, val name: String, val team: Int, val local: Boolean, val spectator: Boolean)
