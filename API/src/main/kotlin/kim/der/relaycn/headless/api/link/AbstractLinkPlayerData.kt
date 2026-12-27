/*
 * Copyright 2020-2025 Dr (dr@der.kim) and contributors.
 */

package kim.der.relaycn.headless.api.link

/**
 * Headless 仿真链路的玩家数据抽象。
 *
 * 用于在 headless 模式下统一访问玩家结算/统计字段（击杀、损失、经济等），并提供必要的刷新与移除入口。
 * 该接口通常由游戏层玩家对象的适配器实现，字段读取语义（快照/实时）由实现决定。写入 [credits]、[team]、
 * [startUnit]、[color]、[aiDifficulty] 等字段可能直接修改底层游戏对象，应由调用方保证处于房间设置或主线程安全区间。
 *
 * ## 边界说明
 *
 * - 统计字段通常来自最近一次 [updateDate] 刷新的底层统计对象
 * - [connectHexID] 是服务器侧识别玩家的稳定连接标识，不保证等同于玩家显示名
 * - [removePlayer] 默认不执行任何动作，只有真实玩家适配器才应覆盖移除逻辑
 * - [surrendered] 用于把原生投降状态透传给排位等结算链路；默认实现可返回 `false`
 *
 * @author Dr (dr@der.kim)
 * @date 2026-04-20
 */
interface AbstractLinkPlayerData {
    /**
     * 刷新/同步玩家数据。
     *
     * 该方法通常会从底层游戏对象拉取最新字段并更新当前实现的缓存。
     * 若实现直接实时读取底层对象，可以把该方法实现为空操作。
     *
     * @author Dr (dr@der.kim)
     * @date 2026-04-20
     */
    fun updateDate()

    /**
     * 玩家是否仍处于有效存活状态。
     *
     * 该字段用于结算、胜利判定和逃跑判断；具体实现可能同时考虑观战、投降、失败标记等底层状态。
     *
     * @author Dr (dr@der.kim)
     * @date 2026-05-29
     */
    val survive: Boolean

    /**
     * 玩家是否已被游戏原生网络层判定为 AFK。
     *
     * 真实 Headless 适配器读取 `PlayerData.ab`；测试替身和非 Headless 实现默认返回 `false`，
     * 避免缺少原生活跃状态时误踢玩家。
     *
     * @author Dr (dr@der.kim)
     * @date 2026-07-20
     */
    val isAfk: Boolean get() = false

    /**
     * 玩家是否已经进入投降状态。
     *
     * 该字段与 [survive] 不同：它保留底层“失败原因是否为投降”的额外语义，供排位结算等链路做专项分支。
     *
     * @author Dr (dr@der.kim)
     * @date 2026-06-30
     */
    val surrendered: Boolean get() = false

    /**
     * 单位击杀数（不含实验单位）。
     *
     * Headless 适配实现绑定原生 TeamStats 引用时为 live 值；
     * 开局/重置后若统计槽被替换，需调用 [updateDate] 重新绑定。
     *
     * @author Dr (dr@der.kim)
     * @date 2026-05-29
     */
    val unitsKilled: Int

    /**
     * 建筑击杀数。
     *
     * 语义对齐游戏结算屏 `Buildings Killed`。
     *
     * @author Dr (dr@der.kim)
     * @date 2026-05-29
     */
    val buildingsKilled: Int

    /**
     * 实验单位击杀数。
     *
     * 与 [unitsKilled] 分开计数，不在接口层合并。
     *
     * @author Dr (dr@der.kim)
     * @date 2026-05-29
     */
    val experimentalsKilled: Int

    /**
     * 单位损失数（不含实验单位）。
     *
     * @author Dr (dr@der.kim)
     * @date 2026-05-29
     */
    val unitsLost: Int

    /**
     * 建筑损失数。
     *
     * @author Dr (dr@der.kim)
     * @date 2026-05-29
     */
    val buildingsLost: Int

    /**
     * 实验单位损失数。
     *
     * @author Dr (dr@der.kim)
     * @date 2026-05-29
     */
    val experimentalsLost: Int

    /**
     * 当前信用点/经济值。
     *
     * 写入该字段会影响底层玩家经济状态，调用方应避免在多人同步敏感阶段随意修改。
     *
     * @author Dr (dr@der.kim)
     * @date 2026-05-29
     */
    var credits: Int

    /**
     * 当前收入速率。
     *
     * 读取底层 `PlayerData` 经济统计中的 `incomeRate`（当前反混淆包为 `T.g`），
     * 表示结算时刻玩家每秒入账的资源速度，不等同于 [credits]。
     *
     * @author Dr (dr@der.kim)
     * @date 2026-07-04
     */
    val incomeRate: Int
        get() = 0

    /**
     * 当前军队与建筑的结算总价值。
     *
     * 对齐游戏原生 `totalValue`，即 `armyValue + buildingValue`；它不是累计收入，也不包含当前余额。
     * 未绑定真实游戏运行态的轻量实现可沿用默认值。
     */
    val totalValue: Int
        get() = 0

    /**
     * 玩家显示名。
     *
     * 该值用于房间展示和命令输出，不应作为玩家唯一身份标识。
     *
     * @author Dr (dr@der.kim)
     * @date 2026-05-29
     */
    var name: String

    /**
     * 连接标识（hex）。
     *
     * 用于服务器侧稳定识别连接与玩家记录；未绑定真实玩家时实现可能抛出异常。
     *
     * @author Dr (dr@der.kim)
     * @date 2026-05-29
     */
    val connectHexID: String

    /**
     * 玩家槽位索引。
     *
     * 该值通常对应游戏原生玩家数组位置，修改时应与房间队伍同步逻辑保持一致。
     *
     * @author Dr (dr@der.kim)
     * @date 2026-05-29
     */
    var index: Int

    /**
     * 队伍编号。
     *
     * 写入该字段可能影响队伍布局和同步数据，调用方应在对应同步边界内修改。
     *
     * @author Dr (dr@der.kim)
     * @date 2026-05-29
     */
    var team: Int

    /**
     * 初始单位编号。
     *
     * 为 `null` 表示未设置或沿用房间默认值；具体编号语义沿用游戏原生协议。
     *
     * @author Dr (dr@der.kim)
     * @date 2026-05-29
     */
    var startUnit: Int?

    /**
     * 颜色索引或颜色值。
     *
     * 具体语义由底层游戏实现决定，调用方不应在该接口层假设颜色表范围。
     *
     * @author Dr (dr@der.kim)
     * @date 2026-05-29
     */
    var color: Int

    /**
     * 读取底层原始颜色覆盖字段。
     *
     * 默认实现把 [color] 当作始终存在的显式值；像原生 `PlayerData.color` 这类可空覆盖字段，
     * 需要由具体实现返回 `null` 以表示“仍沿用游戏默认槽位色”。
     *
     * @return 原始颜色覆盖值；未显式覆盖时返回 `null`
     * @author Dr (dr@der.kim)
     * @date 2026-07-01
     */
    fun rawColorOrNull(): Int? = color

    /**
     * 按底层原始语义恢复颜色覆盖字段。
     *
     * 默认实现只能恢复非空显式值；不区分“未覆盖”和具体颜色的实现会在传入 `null` 时保持原状。
     * 原生 `PlayerData.color` 这类可空字段需要由具体实现覆写，确保能把“未覆盖”状态恢复为 `null`。
     *
     * @param color 原始颜色覆盖值；`null` 表示恢复到未覆盖状态
     * @author Dr (dr@der.kim)
     * @date 2026-07-01
     */
    fun restoreRawColor(color: Int?) {
        color?.let {
            this.color = it
        }
    }

    /**
     * AI 难度。
     *
     * 普通玩家实现可以保留默认值；AI 玩家实现应把该字段映射到底层 AI 难度配置。
     *
     * @author Dr (dr@der.kim)
     * @date 2026-05-29
     */
    var aiDifficulty: Int

    /**
     * 从房间/网络链路移除玩家。
     *
     * 默认实现为空；只有需要支持“主动移除”语义的实现才应覆写该方法。
     * 覆写实现可能触发底层玩家断开、队伍重排或房间状态同步。
     *
     * @author Dr (dr@der.kim)
     * @date 2026-04-20
     */
    fun removePlayer() {}
}
