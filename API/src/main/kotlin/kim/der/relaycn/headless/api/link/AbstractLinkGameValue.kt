/*
 * Copyright 2020-2025 Dr (dr@der.kim) and contributors.
 */

package kim.der.relaycn.headless.api.link

/**
 * 当前房间的只读运行状态。各字段独立采样，网络帧可能领先于本地帧。
 *
 * @property tickHess 本地模拟帧
 * @property tickHeadlessNext 网络层的下一帧
 * @property gameDelta 最近一次更新的帧耗时，单位为毫秒
 * @property gameFPS 游戏容器当前帧率
 *
 * @author Dr (dr@der.kim)
 * @date 2026-06-05
 */
interface AbstractLinkGameValue {
    val tickHess: Int
    val tickHeadlessNext: Int
    val gameDelta: Int
    val gameFPS: Int

    /** 指定的零基槽位是否有玩家。 */
    fun existPlayer(position: Int): Boolean

    /** 玩家存在且尚未战败时返回 true。最终胜负还须结合任务状态与重同步进度。 */
    fun getWin(position: Int): Boolean

    /** 仍有存活参赛者的队伍数，含 AI，未开局时为零。 */
    fun countAliveParticipantTeams(): Int

    /** 仍有存活真人的参赛队伍数，排除生存关刷怪 AI，未开局时为零。 */
    fun countAliveHumanParticipantTeams(): Int
}
