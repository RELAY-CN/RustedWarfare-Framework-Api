/*
 * Copyright 2020-2025 Dr (dr@der.kim) and contributors.
 */

package kim.der.relaycn.headless.api.link.engine

/**
 * MissionEngine 运行态数据访问接口。
 *
 * 仅定义与 MissionEngine 相关的稳定读取字段，便于跨版本迁移时单独收敛变更。
 * 所有字段都是只读快照入口，具体刷新时机由实现决定；调用方不应通过这些字段反向修改底层任务引擎。
 * 生产 Headless 适配必须从当前房间 isolation 投影原生状态，并覆盖带默认实现的终局与 resync 字段；这些
 * 默认值只用于 Fake/Mock 和旧测试兼容，不能视为可直接用于生产结算的真实状态。
 *
 * @author Dr (dr@der.kim)
 * @date 2026-04-08
 */
interface AbstractLinkMissionEngine {
    /**
     * 当前地图是否为生存模式。
     *
     * 生产实现返回服务器有效模式：原生 `MissionEngine.k` 与当前结构化地图配置的 `isSurvival` 取 OR。
     * 配置声明只扩展服务器收尾与结算消费，不写回原生任务字段或 lockstep 状态。为 `false` 时，其它
     * 生存模式字段可能返回默认值或不可用占位值。
     *
     * @author Dr (dr@der.kim)
     * @date 2026-05-29
     */
    val isSurvivalMode: Boolean

    /**
     * 当前生存波次。
     *
     * 从 `0` 开始累加；非生存模式下的返回值由实现决定。
     *
     * @author Dr (dr@der.kim)
     * @date 2026-05-29
     */
    val currentWave: Int

    /**
     * 距离下一波的剩余秒数。
     *
     * `-1` 表示当前不可用，例如非生存模式、战斗失败或无法读取底层倒计时。
     *
     * @author Dr (dr@der.kim)
     * @date 2026-05-29
     */
    val nextWaveSeconds: Int

    /**
     * 生存模式难度。
     *
     * 具体数值含义沿用游戏原生 MissionEngine。
     *
     * @author Dr (dr@der.kim)
     * @date 2026-05-29
     */
    val survivalDifficulty: Int

    /**
     * 是否使用经典生存波次。
     *
     * 该字段用于区分原版固定波次和脚本化波次逻辑。
     *
     * @author Dr (dr@der.kim)
     * @date 2026-05-29
     */
    val isClassicSurvivalWaves: Boolean

    /**
     * 是否使用脚本化波次。
     *
     * 为 `true` 时，终局推进由原生 MissionEngine 脚本列表控制。配置生存声明不会把该值强制为 `true`，
     * 也不会创建原生脚本波次；配置遭遇战的通关只由 [isNativeVictory]（`GameEngine.dq`）承载。
     *
     * @author Dr (dr@der.kim)
     * @date 2026-05-29
     */
    val isScriptedWaves: Boolean

    /**
     * 脚本化生存波次是否已经全部执行完毕。
     *
     * 仅在服务器有效生存模式且 [isScriptedWaves] 为 `true` 时有意义。`true` 表示原生 MissionEngine
     * 已经没有下一波可继续执行（`d()==null`）。配置遭遇战不在脚本耗尽之外产生该终局。
     *
     * @author Dr (dr@der.kim)
     * @date 2026-05-29
     */
    val isScriptedWavesFinished: Boolean

    /**
     * 生存模式是否已经判负。
     *
     * 该字段只描述 raw 状态：原生 survival 为 `MissionEngine.m`，配置遭遇战生存为 `GameEngine.dt`。
     * 二者都不替代 confirmed 团灭或完整游戏胜负事件。调用方不得把它直接写入 Rank 团队结果；需要
     * 不可逆收尾时使用 [isSurvivalDefeatConfirmed] 并同时处理 [isNativeVictory]。
     *
     * @author Dr (dr@der.kim)
     * @date 2026-05-29
     */
    val isSurvivalDefeat: Boolean

    /**
     * 生存判负是否已经通过服务端一致性口径确认。
     *
     * 当前生产实现先纠正 hidden host 造成的 raw `m/dt` 误判，再由游戏主线程在单位表可靠的 tick 尾发布候选；
     * 只有同一 MissionEngine 实例连续 3 次确认所有真人均无存活指挥中心时才返回 `true`。宿主线程不得
     * 为确认该值跨 ClassLoader 重扫原生单位表。
     *
     * 默认 `false` 只为 Fake/Mock 保持保守兼容，避免漏实现时因 raw 瞬态值进入不可逆收尾；生产适配必须
     * 覆盖本属性并实现实例切换、resync 与线程可见性契约。
     *
     * @author Dr (dr@der.kim)
     * @date 2026-07-19
     */
    val isSurvivalDefeatConfirmed: Boolean
        get() = false

    /**
     * 胜负相关原生投影是否处于可消费状态。
     *
     * 重同步保护窗内返回 `false`，调用方必须等待后续稳定 tick，并在发布或提交不可逆副作用前再次检查。
     * 生产实现可对长期异常 quick 状态做有界恢复，但该恢复不能自动放行基于单位表的新失败事实；后者必须
     * 同时检查 [isOutcomeStateReliable]。
     *
     * 默认 `true` 仅保持 Fake/Mock 与旧测试兼容，不代表底层单位表真实可靠；生产适配必须覆盖。
     *
     * @author Dr (dr@der.kim)
     * @date 2026-07-21
     */
    val isOutcomeStateStable: Boolean
        get() = true

    /**
     * 原生单位表是否足以支撑新的失败确认。
     *
     * 与 [isOutcomeStateStable] 的有界恢复不同：quick 状态未明确回到 `IDLE` 时必须返回 `false`，
     * 避免把半恢复空表当成团灭。为 `false` 时禁止发布新的团队判负、确认个人无指挥中心或用 `false`
     * 撤销既有连续快照。
     *
     * 默认 `true` 只供 Fake/Mock 与旧测试兼容；生产适配必须覆盖，不得依赖默认值绕过 resync 门禁。
     *
     * @author Dr (dr@der.kim)
     * @date 2026-07-21
     */
    val isOutcomeStateReliable: Boolean
        get() = true

    /**
     * 在宿主建立新对局代际时封存上一局 native MissionEngine 身份。
     *
     * 生产实现必须在 AutoCheck 注册前完成该动作，使 [isNativeRoundReady] 立即进入未就绪状态；
     * 默认 no-op 仅用于不承载 native 运行态的 Fake/Mock。
     */
    fun beginNativeRound() = Unit

    /**
     * 当前房间 native 对局是否已经完成本局地图与 MissionEngine 换代。
     *
     * 生产实现必须绑定当前 isolation 的新 MissionEngine 身份、网络开局地图确认和地图加载完成状态；
     * 上一局仍为 `true` 的 `dq`、脚本波次和玩家槽在本值为 `false` 时均不可用于 GameOver 或个人阵亡扫描。
     * 本值与 [isOutcomeStateStable] 分工独立：前者保护跨局加载，后者保护 resync 窗口。
     *
     * 默认 `true` 仅供 Fake/Mock 和旧测试兼容；生产适配必须覆盖。
     *
     * @author Dr (dr@der.kim)
     * @date 2026-07-30
     */
    val isNativeRoundReady: Boolean
        get() = true

    /**
     * 原版是否已判胜（`InterfaceEngine.G()` 写入的 `GameEngine.dq`）。
     *
     * 脚本耗尽会走 `d()==null → G()`；`winCondition` 等路径也可直接 `G()`。
     * 服务端收尾应对齐该标志，不能只认脚本列表是否耗尽。`dq=true` 表示通关已经发生，优先级高于
     * 通关后清场产生的 raw 或 confirmed 判负；调用方不得再用目标波、真人数量或 Rank 配置覆盖它。
     *
     * 默认 `false` 供 Fake/Mock；真实 Headless 实现必须读原生 `dq`。
     *
     * @author Dr (dr@der.kim)
     * @date 2026-07-13
     */
    val isNativeVictory: Boolean
        get() = false

    /**
     * 当前任务是否为服务器配置把原生遭遇战外壳扩展为生存模式。
     *
     * 配置遭遇战以玩家所属 team 的原版结果面板状态作为个人失败事实，宿主个人阵亡判负消费方
     * 必须按本值区分两种失败口径，不能对配置遭遇战沿用指挥中心/survive 探测。默认 `false` 仅供
     * Fake/Mock 与旧测试兼容；生产 Headless 适配必须覆盖。
     *
     * @author Dr (dr@der.kim)
     * @date 2026-08-05
     */
    val isConfiguredSkirmishSurvivalMode: Boolean
        get() = false

    /**
     * 在配置遭遇战模式下，指定 team 是否已按原版结果面板确认终局失败（DEFEAT）。
     *
     * 原生 survival 与普通模式恒返回 `false`；调用方应先检查 [isConfiguredSkirmishSurvivalMode]。
     * 终局失败粘滞，PENDING/VICTORY 不返回 `true`。默认 `false` 仅供 Fake/Mock 与旧测试兼容。
     *
     * @author Dr (dr@der.kim)
     * @date 2026-08-05
     */
    fun isConfiguredTeamDefeated(team: Int): Boolean = false
}
