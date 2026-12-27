/*
 * Copyright 2020-2025 Dr (dr@der.kim) and contributors.
 */

package kim.der.relaycn.headless.api.link

/**
 * Headless 房间的游戏设置数据桥接。
 *
 * 该接口把游戏原生房间设置暴露给 Server-Core 的房间、命令与排位逻辑，
 * 避免上层直接依赖游戏类加载器中的混淆字段。实现通常直接读写游戏运行时对象，
 * 因此属性 setter 可能立即改变当前房间状态；调用方应在房间初始化、房间命令或游戏主线程安全区间内使用。
 *
 * ## 并发边界
 *
 * 游戏原生对象不是通用线程安全模型。涉及队伍布局或玩家位置同步的调用应复用 [teamOperationsSyncObject]，
 * 其他设置写入也应避免与游戏主循环、开局流程并发交错。
 *
 * @author Dr (dr@der.kim)
 * @date 2025-02-09
 */
interface AbstractLinkGameServerData {
    /**
     * 队伍与位置操作的同步对象。
     *
     * 该对象来自游戏原生队伍布局逻辑，用于保护玩家位置、队伍、AI 难度等会影响同步状态的批量修改。
     * 调用方不应替换它，只应在需要与游戏层保持一致锁语义时进入 `synchronized` 块。
     *
     * @author Dr (dr@der.kim)
     * @date 2025-02-09
     */
    val teamOperationsSyncObject: Any

    /**
     * 单位上限。
     *
     * 值会映射到游戏房间配置中的最大单位数量，通常在建房或房间设置命令中修改。
     *
     * @author Dr (dr@der.kim)
     * @date 2025-02-09
     */
    var maxUnit: Int

    /**
     * 是否启用共享控制。
     *
     * 该字段控制同队玩家是否可以共享单位控制权，写入后会影响后续房间同步数据。
     *
     * @author Dr (dr@der.kim)
     * @date 2025-02-09
     */
    var sharedControl: Boolean

    /**
     * 迷雾模式。
     *
     * 取值沿用游戏原生整数协议，不在该接口内转换为枚举，避免破坏底层兼容性。
     *
     * @author Dr (dr@der.kim)
     * @date 2025-02-09
     */
    var fog: Int

    /**
     * 禁核弹标志（原生字段名仍为 `nukes`）。
     *
     * 语义与协议 `noNukes` / 配置 `BeanServerConfig.DefRoomConfig.noNukes`
     * 一致：`true`=禁止核弹，`false`=允许。勿按“是否启用”理解字段名。
     * 值会写入当前房间规则；调用方应在开局前完成修改，避免与客户端同步状态不一致。
     *
     * @author Dr (dr@der.kim)
     * @date 2025-02-09
     */
    var nukes: Boolean

    /**
     * 初始资金。
     *
     * 表示房间级默认经济值，不等同于某个玩家当前实时资金。
     *
     * @author Dr (dr@der.kim)
     * @date 2025-02-09
     */
    var credits: Int

    /**
     * 默认 AI 难度。
     *
     * 该值用于新建或批量更新 AI 玩家；若某个 AI 玩家存在单独锁定逻辑，调用方需要在上层处理。
     *
     * @author Dr (dr@der.kim)
     * @date 2025-02-09
     */
    var aiDifficulty: Int

    /**
     * 收入倍率。
     *
     * 取值语义沿用游戏原生浮点配置，调用方负责保证输入范围与客户端 UI 一致。
     *
     * @author Dr (dr@der.kim)
     * @date 2025-02-09
     */
    var income: Float

    /**
     * 初始单位模式。
     *
     * 取值沿用游戏原生整数协议，通常由房间设置命令或配置文件直接传入。
     *
     * @author Dr (dr@der.kim)
     * @date 2025-02-09
     */
    var startingUnits: Int

    /**
     * 创建未绑定玩家数据占位对象。
     *
     * 该占位对象用于 `PlayerHess` 尚未绑定真实游戏玩家数据时的默认值。
     * 统计类字段、连接标识和刷新操作会抛出异常；
     * 少量可写字段保留默认值，仅用于避免对象构造期空引用扩散。
     *
     * @return 未绑定真实玩家的占位 [AbstractLinkPlayerData]
     * @throws Exception 当读取需要真实玩家对象的字段时抛出
     * @author Dr (dr@der.kim)
     * @date 2025-06-18
     */
    fun getDefPlayerData(): AbstractLinkPlayerData =
        object : AbstractLinkPlayerData {
            private val error: () -> Nothing
                get() = throw Exception("[Player] No Bound PlayerData")

            override fun updateDate() {
                throw Exception("[Player] No Bound PlayerData")
            }

            override val survive get() = error()
            override val unitsKilled get() = error()
            override val buildingsKilled get() = error()
            override val experimentalsKilled get() = error()
            override val unitsLost get() = error()
            override val buildingsLost get() = error()
            override val experimentalsLost get() = error()
            override var credits: Int = 0
            override var name: String = ""
            override val connectHexID get() = error()
            override var index = 0
            override var team = 0
            override var startUnit: Int? = 0
            override var color = 0
            override var aiDifficulty = 0
        }

    /**
     * 按玩家位置获取真实玩家数据桥接。
     *
     * [position] 使用游戏原生玩家槽位索引。实现应返回绑定到底层玩家对象的适配器，
     * 使上层可以读取战斗统计、名称、队伍和经济等字段。
     *
     * @param position 玩家槽位索引
     * @return 已绑定底层玩家对象的玩家数据桥接
     * @throws Exception 当指定位置没有可绑定玩家，或底层实现无法提供玩家数据时抛出
     * @author Dr (dr@der.kim)
     * @date 2025-02-09
     */
    @Throws(Exception::class)
    fun getPlayerData(position: Int): AbstractLinkPlayerData

    /**
     * 按玩家位置获取 AI 玩家数据桥接。
     *
     * 该入口用于区分 AI 玩家与普通玩家的数据访问路径。具体实现可以复用 [getPlayerData]，
     * 也可以返回带有 AI 难度、锁定状态等额外语义的适配器。
     *
     * @param position AI 玩家槽位索引
     * @return 已绑定底层 AI 玩家对象的玩家数据桥接
     * @throws Exception 当指定位置没有可绑定 AI 玩家，或底层实现无法提供玩家数据时抛出
     * @author Dr (dr@der.kim)
     * @date 2025-02-09
     */
    fun getPlayerAIData(position: Int): AbstractLinkPlayerData
}

/**
 * 生成旧版规则摘要字符串。
 *
 * 该字符串用于保持排位、日志或兼容上报中的历史字段名与拼接顺序。
 * `sharedcontrol`、`aiDifficuld`、`startingunits` 等拼写保留历史输出，不应在该兼容入口中修正。
 *
 * @return 按旧版字段名拼接的房间规则摘要
 * @author Dr (dr@der.kim)
 * @date 2025-02-09
 */
fun AbstractLinkGameServerData.toLegacyRuleString(): String =
    "maxUnit=$maxUnit, sharedcontrol=$sharedControl, fog=$fog, nukes=$nukes," +
        " credits=$credits, aiDifficuld=$aiDifficulty, income=$income, startingunits=$startingUnits"
