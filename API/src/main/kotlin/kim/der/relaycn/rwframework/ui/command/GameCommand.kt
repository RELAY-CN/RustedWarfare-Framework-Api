package kim.der.relaycn.rwframework.ui

/**
 * 向业务客户端提交的操作意图；宿主执行时负责权限、阶段和参数校验。
 */
sealed class GameCommand {
    /**
     * 创建房间并配置本地玩家与联机选项。
     *
     * @property playerName 本地玩家显示名
     * @property password 入房密码；null 表示未设置
     * @property publicRoom 是否向公开服务器目录公布房间
     * @property useMods 是否允许按宿主规则使用模组
     */
    data class HostRoom(val playerName: String, val password: String? = null, val publicRoom: Boolean = false, val useMods: Boolean = true) : GameCommand()
    /**
     * 加入目标服务器，成功结果必须等到入房握手完成。
     *
     * @property address 宿主支持的连接地址，具体语法由宿主解析
     * @property playerName 入房时使用的显示名
     * @property password 入房密码；null 表示不提供
     */
    data class JoinServer(val address: String, val playerName: String, val password: String? = null) : GameCommand()
    /**
     * 取消当前尚未完成的加入操作，是否存在连接由宿主执行时判断。
     */
    object CancelJoin : GameCommand()
    /**
     * 更新房间配置，宿主须重新校验房主权限及开局状态。
     *
     * @property options 要应用的房间选项
     */
    data class ConfigureRoom(val options: RoomOptions) : GameCommand()
    /**
     * 调整玩家队伍或观战状态。
     *
     * @property playerId 当前房间快照中的玩家 ID
     * @property team 目标引擎队伍编号
     * @property spectator 是否将该玩家设为观战状态
     */
    data class SetPlayerTeam(val playerId: Int, val team: Int, val spectator: Boolean = false) : GameCommand()
    /**
     * 请求移除房间玩家，由宿主校验管理权限。
     *
     * @property playerId 当前房间快照中的目标玩家 ID
     */
    data class KickPlayer(val playerId: Int) : GameCommand()
    /**
     * 请求开始当前房间的游戏，宿主执行时重新校验开局条件。
     */
    object StartGame : GameCommand()
    /**
     * 从已公布的地图启动单人游戏。
     *
     * @property mapId [GameSnapshot.maps] 中的地图标识
     * @property difficulty 原版引擎的 AI 难度级别，合法范围由宿主校验
     * @property skirmish 遭遇战 AI 配置，省略时使用宿主默认值，其他地图须省略
     */
    data class StartSinglePlayer(
        val mapId: String,
        val difficulty: Int = 0,
        val skirmish: SkirmishOptions? = null,
    ) : GameCommand()
    /**
     * 请求暂停当前游戏，实际可用性及联机限制由宿主决定。
     */
    object PauseGame : GameCommand()
    /**
     * 请求继续当前游戏，通常由 [GameSnapshot.canResume] 提示可用性。
     */
    object ResumeGame : GameCommand()
    /**
     * 退出当前游戏或房间，具体连接清理由宿主负责。
     *
     * @property reason 传递给宿主或连接对端的离开原因
     */
    data class LeaveGame(val reason: String = "User left") : GameCommand()
    /**
     * 请求结束当前对局并回到联机房间，由宿主校验权限。
     */
    object ReturnToRoom : GameCommand()
    /**
     * 发送房间聊天消息。
     *
     * @property text 消息正文，空白及长度限制由宿主校验
     * @property teamOnly 是否只向队友发送
     */
    data class SendChat(val text: String, val teamOnly: Boolean = false) : GameCommand()
    /**
     * 提交设置变更；插件装饰客户端将原生与插件设置放入同一事务。
     *
     * @property values 设置 ID 到新字符串值的映射，未出现的键不在本次变更范围内
     */
    data class ApplySettings(val values: Map<String, String>) : GameCommand()
}
