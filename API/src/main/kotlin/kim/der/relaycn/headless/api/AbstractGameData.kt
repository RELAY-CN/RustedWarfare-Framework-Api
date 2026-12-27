/*
 * Copyright 2020-2025 Dr (dr@der.kim) and contributors.
 */

package kim.der.relaycn.headless.api

/**
 * Headless 帧内指令包缓存。
 *
 * 该接口用于暂存需要由 headless 网络层转发/执行的“单位操作”类指令包。
 * 将操作分为“当前帧必须执行”和“下一帧执行”两类，以便在不改变引擎时序的前提下避免状态分叉。
 *
 * @author Dr (dr@der.kim)
 * @date 2025-05-19
 */
interface AbstractGameData {
    /**
     * 当前帧必须执行的单位操作包。
     *
     * 典型场景是开局阶段的 Init Unit：若延后一帧可能触发错误状态（例如直接判负）。
     * 写入方应保证字节数组已经按游戏协议完成编码；该接口不会复制或校验包内容。
     *
     * 注意：除非明确需要，否则不推荐滥用该列表；频繁插入可能导致房间状态出现分叉（不同步）。
     *
     * @author Dr (dr@der.kim)
     * @date 2026-06-05
     */
    val commandPacketList: MutableList<ByteArray>

    /**
     * 下一帧执行的单位操作包。
     *
     * 对于不要求“同帧生效”的操作，优先放入该列表以获得更稳定的时序。
     * 调用方不应复用或异步修改已加入的字节数组，避免网络层读取时看到半更新内容。
     *
     * @author Dr (dr@der.kim)
     * @date 2026-06-05
     */
    val commandPacketNextFrameList: MutableList<ByteArray>
}
