/*
 * Copyright 2020-2025 Dr (dr@der.kim) and contributors.
 */

package kim.der.relaycn.headless.api.scripts

/**
 * Headless 多人脚本桥接接口。
 *
 * 该接口用于将“多人脚本”相关操作从具体引擎实现中隔离出来，以便 Server-Core
 * 通过稳定抽象触发游戏原生多人脚本入口。
 *
 * ## 使用边界
 *
 * - 实现通常会转发到 Rusted Warfare 原生 `Multiplayer` 脚本对象
 * - 方法调用会改变房间、AI 或网络引擎状态，不是只读查询
 * - 调用方应在 headless 模块完成初始化、脚本 root 可用之后再使用该接口
 *
 * ## 线程语义
 *
 * 底层游戏脚本通常不是线程安全对象。若调用发生在非游戏主循环线程，调用方或实现需要先切换到
 * [kim.der.relaycn.headless.api.AbstractGameFunction.suspendMainThreadOperations] 约束的主线程入口。
 *
 * @author Dr (dr@der.kim)
 * @date 2025-05-19
 */
interface AbstractScriptMultiPlayer {
    /**
     * 通过游戏原生多人脚本添加一个 AI 玩家。
     *
     * 该方法会触发底层网络引擎创建 AI 连接或玩家槽位，调用前应确保房间仍允许新增 AI。
     * 具体 AI 数量限制、槽位选择和失败行为由实现绑定的游戏脚本决定。
     *
     * @author Dr (dr@der.kim)
     * @date 2026-06-05
     */
    fun addAi()

    /**
     * 通过游戏原生多人脚本启动多人游戏流程。
     *
     * 该方法通常会触发地图、玩家队伍、网络房间状态等一组原生状态写入。
     * 调用方应避免在房间已经进入启动中或已开始状态时重复调用。
     *
     * @author Dr (dr@der.kim)
     * @date 2026-06-05
     */
    fun multiplayerStart()
}
