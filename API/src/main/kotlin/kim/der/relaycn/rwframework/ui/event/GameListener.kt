package kim.der.relaycn.rwframework.ui

/**
 * 业务快照与事件接收者；客户端可从引擎线程回调，更新 UI 前需通过 [UiHost.post] 调度。
 */
interface GameListener {
    /**
     * 接收已发布的状态，用它替换界面的旧展示状态。
     *
     * @param snapshot 最新业务快照，初次交付时机由客户端实现决定
     */
    fun onSnapshot(snapshot: GameSnapshot)
    /**
     * 接收聊天、通知或加载等瞬时事件。
     *
     * @param event 本次业务事件，不保证会在后续快照中重复出现
     */
    fun onEvent(event: GameEvent)
}
