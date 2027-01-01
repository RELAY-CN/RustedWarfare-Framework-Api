package kim.der.relaycn.rwframework.protocol

import kim.der.relaycn.rwframework.ui.CommandResult
import kim.der.relaycn.rwframework.ui.GameClient
import kim.der.relaycn.rwframework.ui.GamePhase
import kim.der.relaycn.rwframework.ui.RoomSnapshot

/**
 * 宿主向可选联机协议发布的通用游戏服务。
 *
 * 网络消息、认证凭据和会话状态由协议插件维护。除继承的 [GameClient] 操作外，所有方法都在宿主的游戏线程调用。
 * 房主用 [GameClient.submit] 管理本地房间，由协议插件独占网络监听。兼容模式通过 [originalProtocol] 建房和连接。
 *
 * @author OpenAI Codex
 * @date 2027-01-01
 */
interface GameProtocolHost : GameClient {
    /**
     * 单位在当前世界中的公开状态，不包含隐藏目标或原版对象引用。
     *
     * @property id 当前房间内稳定的单位标识
     * @property type 宿主用于选择单位外观的类型标识
     * @property owner 单位所属玩家槽位；引擎保留单位可使用负值
     * @property x 世界横坐标
     * @property y 世界纵坐标
     * @property height 单位高度
     * @property angle 单位绘制朝向
     * @property health 当前生命值
     * @property maxHealth 生命值上限
     * @property built 建造进度，范围为 0 到 1，1 表示建造完成
     * @author OpenAI Codex
     * @date 2027-01-01
     */
    data class UnitSnapshot(
        val id: Long,
        val type: String,
        val owner: Int,
        val x: Float,
        val y: Float,
        val height: Float,
        val angle: Float,
        val health: Float,
        val maxHealth: Float,
        val built: Float,
    )

    /**
     * 尚未由本地引擎执行的玩家操作；发送方身份由协议会话决定。
     *
     * @property kind 引擎操作类别
     * @property units 操作涉及的单位标识
     * @property x 世界横坐标
     * @property y 世界纵坐标
     * @property target 目标单位标识
     * @property action 引擎可识别的具名动作
     * @property queued 是否将操作加入队列
     * @author OpenAI Codex
     * @date 2027-01-01
     */
    data class PlayerAction(
        val kind: Kind,
        val units: List<Long>,
        val x: Float = 0f,
        val y: Float = 0f,
        val target: Long = 0,
        val action: String = "",
        val queued: Boolean = false,
    ) {
        /**
         * 引擎接受的通用单位操作。
         *
         * @author OpenAI Codex
         * @date 2027-01-01
         */
        enum class Kind {
            /** 移动到指定位置。 */
            MOVE,
            /** 攻击指定单位。 */
            ATTACK,
            /** 向指定位置攻击移动。 */
            ATTACK_MOVE,
            /** 巡逻到指定位置。 */
            PATROL,
            /** 修理指定单位。 */
            REPAIR,
            /** 护卫指定单位。 */
            GUARD,
            /** 发起建造操作。 */
            BUILD,
            /** 停止当前操作。 */
            STOP,
            /** 发起引擎支持的具名动作。 */
            ACTION,
        }
    }

    /**
     * 单个玩家的战争迷雾网格。
     *
     * @property width 网格宽度
     * @property height 网格高度
     * @property cells 按引擎的 `x * height + y` 顺序排列，长度为宽乘高。消费者跨线程或延迟使用前应复制
     * @author OpenAI Codex
     * @date 2027-01-01
     */
    data class FogSnapshot(val width: Int, val height: Int, val cells: ByteArray)

    /**
     * 只包含指定玩家可见状态的完整帧。
     *
     * @property tick 房主递增的帧编号
     * @property credits 接收玩家的当前资金
     * @property fog 接收玩家的迷雾网格
     * @property units 此帧允许接收玩家看到的全部单位
     * @author OpenAI Codex
     * @date 2027-01-01
     */
    data class PlayerFrame(
        val tick: Long,
        val credits: Double,
        val fog: FogSnapshot,
        val units: List<UnitSnapshot>,
    )

    /**
     * 房主监听端口；值为 `0` 时由系统分配端口。
     *
     * @author OpenAI Codex
     * @date 2027-01-01
     */
    val port: Int

    /**
     * 设置本地引擎的模拟权限。
     *
     * 房主在建房前取得模拟权，离房时先撤销再调用 [stopSession]。客户端在连接前停止单位、经济和迷雾的本地推进。
     *
     * @param authoritative 是否由本机负责推进游戏世界
     * @author OpenAI Codex
     * @date 2027-01-01
     */
    fun setAuthority(authoritative: Boolean)

    /**
     * 在认证完成后创建或恢复固定玩家槽位。
     *
     * @param id 协议会话分配的玩家槽位
     * @param name 已认证玩家名称
     * @author OpenAI Codex
     * @date 2027-01-01
     */
    fun playerJoined(id: Int, name: String)

    /**
     * 应用房主发送的完整可见帧，并清理本帧缺席的单位。
     *
     * @param frame 当前玩家可见的世界帧
     * @author OpenAI Codex
     * @date 2027-01-01
     */
    fun receiveFrame(frame: PlayerFrame)

    /**
     * 更新从房主接收的房间展示状态，不得启动本地模拟。
     *
     * @param room 房间玩家和选项
     * @param phase 房间阶段，只允许 `ROOM` 或 `PLAYING`
     * @author OpenAI Codex
     * @date 2027-01-01
     */
    fun receiveRoom(room: RoomSnapshot, phase: GamePhase)

    /**
     * 取出尚未执行的本地操作。
     *
     * @return 新列表；返回的操作仍由协议负责校验和执行
     * @author OpenAI Codex
     * @date 2027-01-01
     */
    fun drainActions(): List<PlayerAction>

    /**
     * 清理当前协议会话关联的引擎状态，恢复普通单机和菜单的帧驱动，保留宿主应用。
     *
     * @author OpenAI Codex
     * @date 2027-01-01
     */
    fun stopSession()

    /**
     * 返回仅在建房或连接前明确选择兼容模式时使用的原版协议。
     *
     * @return 由宿主提供并由调用方关闭的原版协议实例
     * @author OpenAI Codex
     * @date 2027-01-01
     */
    fun originalProtocol(): GameProtocol

    /**
     * 读取当前世界中的单位快照列表。
     *
     * @return 当前世界中的单位快照列表
     * @author OpenAI Codex
     * @date 2027-01-01
     */
    fun units(): List<UnitSnapshot>

    /**
     * 检查某玩家当前是否能看到一个单位。
     *
     * @param player 已认证玩家槽位
     * @param unit 待检查的单位快照
     * @return true 表示允许将该单位放入玩家帧
     * @author OpenAI Codex
     * @date 2027-01-01
     */
    fun visible(player: Int, unit: UnitSnapshot): Boolean

    /**
     * 读取玩家当前资金。
     *
     * @param player 已认证玩家槽位
     * @return 当前资金
     * @author OpenAI Codex
     * @date 2027-01-01
     */
    fun credits(player: Int): Double

    /**
     * 读取指定玩家的战争迷雾网格。
     *
     * @param player 已认证玩家槽位
     * @return 网格尺寸与单元格数据，消费者应在跨线程或延迟使用前复制数组
     * @author OpenAI Codex
     * @date 2027-01-01
     */
    fun fog(player: Int): FogSnapshot

    /**
     * 检查世界坐标是否在地图范围内。
     *
     * @param x 世界横坐标
     * @param y 世界纵坐标
     * @return true 表示坐标在地图范围内
     * @author OpenAI Codex
     * @date 2027-01-01
     */
    fun insideMap(x: Float, y: Float): Boolean

    /**
     * 原子校验并执行一个已认证玩家的操作。
     *
     * @param player 已认证操作发起者
     * @param action 待校验的通用游戏操作
     * @return 执行结果；Rejected 表示引擎没有部分执行该操作
     * @author OpenAI Codex
     * @date 2027-01-01
     */
    fun execute(player: Int, action: PlayerAction): CommandResult
}
