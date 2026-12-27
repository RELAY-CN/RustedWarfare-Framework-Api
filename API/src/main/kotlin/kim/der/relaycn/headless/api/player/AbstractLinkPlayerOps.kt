/*
 * Copyright 2020-2026 Dr (dr@der.kim) and contributors.
 */

package kim.der.relaycn.headless.api.player

/**
 * Headless 原生玩家槽位操作桥接。
 *
 * 与 `AbstractLinkGameNet`（网络生命周期）分离：
 * 扩容、迁位等必须在房间 isolation loader 内碰 `PlayerData` 的副作用集中在此接口。
 * 宿主 rank / 插件禁止 `new GameNetServerRuntimeLink` / `GameHessPlayerRuntimeLink`。
 *
 * @author Dr (dr@der.kim)
 * @date 2026-07-13
 */
interface AbstractLinkPlayerOps {
    /**
     * 确保原生玩家槽位容量至少为 [slotCapacity]。
     *
     * 对应原版 `PlayerData.b(n, true)` / `setMaxTeamId`。进房用 `getNullSite()` 只扫
     * `0 until PlayerData.c`；选图把 `maxPlayer` 写成更大值后必须再调本接口，否则会踢
     * `No free slots on server`。
     *
     * @param slotCapacity 需要的参赛槽位数，通常等于当前房间 `config.maxPlayer`
     */
    fun ensurePlayerSlotCapacity(slotCapacity: Int)

    /**
     * 在原生网络层把玩家从 [fromSite] 迁到 [toSite] 并写入 [team]（观战迁位等）。
     *
     * 实现侧负责扩容、move 与写队。
     *
     * @param fromSite 当前槽位（0-based）
     * @param toSite 目标槽位（0-based）
     * @param team 目标队伍号
     */
    fun moveNativePlayerToSlot(
        fromSite: Int,
        toSite: Int,
        team: Int,
    )

    /**
     * 在 isolation 内按槽位与连接标识校验身份后，清理离线玩家的原生单位与槽位。
     *
     * 宿主插件只能传入 loader 中性值（槽位索引与 `connectHexID`），不得持有或构造
     * `GameHessPlayerRuntimeLink` / 原生 `PlayerData`。实现侧必须：
     * 1. 用当前 isolation 的玩家表读取 [playerIndex]；
     * 2. 核对槽位 `connectHexID` 是否仍等于 [expectedConnectHexID]；
     * 3. 匹配时走完整原生单位删除入口，再移除原生玩家；
     * 4. 槽位空或身份失配时返回 `false`，不得误删。
     *
     * @param playerIndex 原生玩家槽位（0-based）
     * @param expectedConnectHexID 离线代际冻结的连接十六进制 ID
     * @return 已完成单位与原生玩家移除时为 `true`；槽位空或身份失配为 `false`
     * @author Dr (dr@der.kim)
     * @date 2026-07-23
     */
    fun removeDisconnectedNativePlayerIfCurrent(
        playerIndex: Int,
        expectedConnectHexID: String,
    ): Boolean
}
