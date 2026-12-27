/*
 * Copyright 2020-2026 Dr (dr@der.kim) and contributors.
 */

package kim.der.relaycn.headless.api.room

/**
 * Headless 房间开局、规则与固定 AI 原生态写回桥接。
 *
 * 与 `AbstractLinkGameNet`（网络生命周期）分离：
 * 原生多人脚本启动、选图后/开局前后的规则重装、固定 AI 字段回写等整房原生副作用集中在此接口。
 * 宿主 rank 禁止 `new GameNetRoomRuntimeLink()`，必须经模块 [AbstractLinkRoomOps] 进入 isolation loader。
 *
 * @author Dr (dr@der.kim)
 * @date 2026-07-13
 */
interface AbstractLinkRoomOps {
    /**
     * 在当前房间 isolation 内初始化原生脚本根、重写已选地图并启动多人脚本。
     *
     * 调用方不得绕过该入口直接调用 `multiplayerStart()`；原生 `Root` 首次初始化会回写默认地图，
     * 必须在同一 ClassLoader 内重新提交 `ServerRoom.maps` 后才能正式开局。
     *
     * @author Dr (dr@der.kim)
     * @date 2026-07-28
     */
    fun startNativeMultiplayerScript()

    /**
     * 按当前房间配置重装固定 AI 并写回原生规则（战役室/选图后）。
     */
    fun reapplyConfiguredRoomRulesForNativeStart()

    /**
     * 在本房间 isolation 内核验固定 AI 的在线身份、原生槽位和约束，不创建或修补玩家。
     *
     * 宿主恢复准入和原生装槽共用该校验；持 team 锁读取，不能按槽号相同替代原生对象身份相同。
     * @throws ConfiguredRoomRulesRetryRequiredException 任一固定 AI 未就绪，调用方必须保持准入关闭
     */
    fun validateConfiguredFixedAiSlots()

    /**
     * 原生 `multiplayerStart()` 之后把固定 AI 槽位字段写回原生 PlayerData。
     *
     * 原生开局会重建 PlayerData，战役室写入可能失效，需在开局后回写。
     */
    fun reapplyNativeFixedAiFieldsAfterNativeStart()

    /**
     * 未显式声明 `def.aiDifficulty` 时，用固定 AI 槽位最高难度回填房间默认 AI 难度。
     *
     * @param respectExplicitDefAiDifficulty 为 true 且 [explicitDefAiDifficulty] 为 true 时不覆盖
     * @param explicitDefAiDifficulty 结构化选图是否显式声明了 def.aiDifficulty
     */
    fun syncGlobalAiDifficultyFromConfiguredFixedSlots(
        respectExplicitDefAiDifficulty: Boolean = false,
        explicitDefAiDifficulty: Boolean = false,
    )
}
