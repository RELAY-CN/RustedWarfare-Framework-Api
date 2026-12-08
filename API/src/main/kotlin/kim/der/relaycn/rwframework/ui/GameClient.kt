package kim.der.relaycn.rwframework.ui

/** 游戏业务边界。实现负责把命令串行送入引擎线程；展示层不持有原版引擎对象。 */
interface GameClient {
    /**
     * 读取当前业务快照，不注册后续更新。
     *
     * @return 当前阶段、房间和设置等展示数据
     */
    fun snapshot(): GameSnapshot
    /**
     * 订阅业务快照与事件。
     *
     * 监听器可能在引擎线程调用，更新 UI 前应通过 UiHost.post 调度；初始快照的交付时机由实现决定，
     * 需要立即展示时显式读取 snapshot。订阅不转移客户端所有权。
     *
     * @param listener 快照和事件接收者
     * @return 调用方负责关闭的订阅句柄
     */
    fun subscribe(listener: GameListener): Subscription
    /**
     * 把业务命令交给引擎串行处理，通过回调报告结果。
     *
     * 加入房间的成功以握手完成为准。回调线程由实现决定，界面关闭后应忽略迟到回调。
     *
     * @param command 待执行的业务操作
     * @param completion 结果接收者，不能假定在渲染线程执行
     */
    fun submit(command: GameCommand, completion: (CommandResult) -> Unit)
}
