package kim.der.relaycn.rwframework.ui

/**
 * 原版页面所需的可选业务服务，通过 `client as? GameContent` 发现。
 *
 * 宿主仅公布实际实现的能力。内容更新后应通过原有 [GameListener.onSnapshot] 通知界面重新读取；
 * 返回的列表必须脱离引擎可变集合。请求在引擎线程执行，完成回调恰好调用一次，UI 负责切回宿主线程。
 */
interface GameContent {
    /**
     * 读取已发布的内容状态，不触发网络请求或磁盘扫描。
     *
     * @return 当前目录与能力，集合须与引擎可变集合分离
     */
    fun content(): GameContentSnapshot

    /**
     * 执行强类型页面动作；不支持、权限不足或过期的条目必须返回拒绝，禁止报告假成功。
     *
     * @param request 操作及业务标识，标识由内容快照提供，不能直接作为未校验路径使用
     * @param completion 操作真实完成后的唯一回调；失败原因适合向用户展示
     */
    fun request(request: GameContentRequest, completion: (GameContentResult) -> Unit)
}
