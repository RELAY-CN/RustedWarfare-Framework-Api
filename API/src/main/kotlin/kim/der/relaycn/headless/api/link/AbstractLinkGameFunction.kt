/*
 * Copyright 2020-2025 Dr (dr@der.kim) and contributors.
 */

package kim.der.relaycn.headless.api.link

/**
 * Headless 游戏全局操作入口。
 *
 * 该接口暴露少量需要直接委托到底层游戏对象的全局动作，例如同步、暂停、返回战役室和保存。
 * 实现通常运行在 headless 游戏主线程或由主线程任务队列调度，调用方不应把这些方法当作普通纯函数使用。
 *
 * @author Dr (dr@der.kim)
 * @date 2026-05-29
 */
interface AbstractLinkGameFunction {
    /**
     * 触发全体玩家同步。
     *
     * 用于把当前房间或游戏状态刷新到所有连接端。具体同步内容由底层游戏实现决定，调用方应避免在高频循环中重复调用。
     *
     * @author Dr (dr@der.kim)
     * @date 2026-05-29
     */
    fun allPlayerSync()

    /**
     * 刷新当前房间的展示态同步。
     *
     * 用于未开局阶段把玩家名、颜色、管理员标记、地图名等房间展示信息广播给所有连接端。
     * 与 [allPlayerSync] 不同，该入口不应触发原生重型 `resync/save` 链路。
     *
     * @author Dr (dr@der.kim)
     * @date 2026-06-28
     */
    fun refreshRoomDisplay()

    /**
     * 设置游戏暂停状态。
     *
     * 该方法会把暂停意图传递给底层游戏对象；重复传入相同值应保持幂等。
     *
     * @param pause `true` 表示暂停游戏，`false` 表示恢复游戏
     * @author Dr (dr@der.kim)
     * @date 2026-05-29
     */
    fun pauseGame(pause: Boolean)

    /**
     * 返回战役室。
     *
     * 该入口通常用于游戏结束、管理命令或异常收尾场景。倒计时语义由底层游戏实现解释。
     *
     * @param time 倒计时
     * @author Dr (dr@der.kim)
     * @date 2026-05-29
     */
    fun battleRoom(time: Int = 5)

    /**
     * 保存当前游戏状态。
     *
     * 实现可能写入本地 save 文件或委托底层游戏保存流程；调用方应把它视为有 I/O 副作用的操作。
     *
     * @author Dr (dr@der.kim)
     * @date 2026-05-29
     */
    fun saveGame()

    /**
     * 清理当前游戏会话。
     *
     * 该入口对应游戏退出和清理链路，可能释放底层游戏对象、断开状态或触发后续生命周期事件。
     *
     * @author Dr (dr@der.kim)
     * @date 2026-05-29
     */
    fun clean()
}
