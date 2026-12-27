/*
 * Copyright 2020-2025 Dr (dr@der.kim) and contributors.
 */

package kim.der.relaycn.headless.api

/**
 * Headless 运行期功能桥接接口。
 *
 * 为注入层提供执行“必须在游戏主线程完成”的操作入口，并暴露少量与兼容模式相关的运行态数据。
 * 该接口由游戏注入层实现，调用方应通过 [HeadlessGame.gameFunction] 使用当前模块对应实例。
 *
 * ## 线程语义
 *
 * [suspendMainThreadOperations] 是跨线程进入游戏主循环的安全入口。涉及创建单位、触发同步、
 * 修改地图或调用游戏内部非线程安全对象的逻辑，应通过该入口排队到主线程执行。
 *
 * ## 跨 loader 宿主入口
 *
 * 宿主在选定房间后取得本接口，原生对象由本局隔离实现访问。仅提供调度的实现调用同步或创建单位操作时
 * 抛出 [UnsupportedOperationException]，防止调用方误判为已提交。
 *
 * @author Dr (dr@der.kim)
 * @date 2025-05-19
 */
interface AbstractGameFunction {
    /**
     * 在游戏主线程（Loop）中执行指定操作。
     *
     * 用于避免引擎内部非线程安全逻辑被并发调用；实现通常会将 [run] 安排到主线程队列中执行。
     * 该方法名称保留历史语义，不表示 Kotlin 协程挂起函数。
     *
     * @param run 需要在主线程执行的任务
     * @author Dr (dr@der.kim)
     * @date 2026-04-23
     */
    fun suspendMainThreadOperations(run: Runnable)

    /**
     * 当前地图宽高（来自引擎地图对象字段）。
     *
     * 返回数组约定为：`[width, height]`，下标 `0` 为宽度，下标 `1` 为高度。
     * 该数组只表示当前读取时的地图尺寸，不承担不可变快照语义；调用方只应读取，不应修改返回数组。
     *
     * @author Dr (dr@der.kim)
     * @date 2026-06-05
     */
    val neverEnd: IntArray

    /**
     * 将 headless 命令缓存搬运到原生命令控制器。
     *
     * 宿主侧 `ValueLinkMixin` 经 [HeadlessGame.gameFunction] 调用本入口，避免读取其他房间的引擎静态字段。
     *
     * @author Dr (dr@der.kim)
     * @date 2026-07-13
     */
    fun flushPendingCommandPackets() {
        throw UnsupportedOperationException("flushPendingCommandPackets")
    }

    /**
     * 在发 START_GAME 前准备 ready / lockstep 同步状态。
     *
     * 宿主侧 `GameNetStartSynchronizationMixin` 经模块门面进入当前房间。
     *
     * @author Dr (dr@der.kim)
     * @date 2026-07-13
     */
    fun prepareStartGameSynchronization() {
        throw UnsupportedOperationException("prepareStartGameSynchronization")
    }

    /**
     * 注册一次开局 tick0 的单位创建请求。
     *
     * 请求只登记单位类型与地图绝对坐标，不会在调用线程直接触碰原生单位表或命令队列；真实 Headless 实现会在同一
     * isolation 的网络帧入口消费请求，并在 flush 前写入 lockstep 命令。
     * 调用方必须在首个 tick0 网络帧消费前登记；活动对局已进入 tick1 后无法回补 tick0，真实实现会记录警告并
     * 丢弃晚到请求，不会降级成 tick1 创建或把请求泄漏到下一局。
     *
     * @param team 原生 BUILD 命令的发起者/队伍索引
     * @param unitName 要创建的原生单位名或数字 ID
     * @param x 地图世界绝对 X 坐标
     * @param y 地图世界绝对 Y 坐标
     * @author Dr (dr@der.kim)
     * @date 2026-08-07
     */
    fun createUnitAtTickZero(
        team: Int,
        unitName: String,
        x: Float,
        y: Float,
    ) {
        throw UnsupportedOperationException("createUnitAtTickZero")
    }
}
