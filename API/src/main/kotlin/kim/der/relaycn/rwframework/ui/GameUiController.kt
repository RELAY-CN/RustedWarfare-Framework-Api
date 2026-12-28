package kim.der.relaycn.rwframework.ui

/** 替换展示实例不关闭 GameClient，因此切换 UI 和 Surface 重建不会隐含断开房间。
 *
 * 所有调用必须在宿主渲染线程串行执行；本类不提供并发互斥。
 */
class GameUiController(private val client: GameClient, private val host: UiHost) : AutoCloseable {
    private var current: GameUi? = null
    private var subscription: Subscription? = null
    private var generation = 0L
    private var paused = false
    /**
     * 当前界面是否请求显示游戏背景；没有绑定界面时为 false。
     */
    val showsGameBackground: Boolean get() = current?.showsGameBackground == true

    /**
     * 先释放旧界面，再绑定新界面并交付尺寸及当前快照。
     *
     * 通过实例检查后，替换失败会尝试关闭新界面并传播原异常；清理异常附加为 suppressed，不恢复旧界面。
     * 只对业务订阅使用代次隔离，UI 自行发起的命令和输入回调仍需自行处理失效。
     *
     * @param ui 新实例，其关闭责任交由 Controller
     * @throws IllegalArgumentException 传入的正是当前实例
     */
    fun replace(ui: GameUi) {
        require(ui !== current) { "UI is already attached" }
        try {
            detach()
            val attachedGeneration = generation
            val renderThread = Thread.currentThread()
            ui.attach(client, host)
            current = ui
            ui.resize(host.width, host.height)
            val listener = object : GameListener {
                private val sequence = java.util.concurrent.atomic.AtomicLong()
                private var delivered = 0L

                override fun onSnapshot(snapshot: GameSnapshot) {
                    val order = sequence.incrementAndGet()
                    dispatch(Thread.currentThread() === renderThread) {
                        // 后台通知可能晚于同帧已交付的状态到达，不能让旧菜单重新出现。
                        if (order > delivered) {
                            delivered = order
                            it.onSnapshot(snapshot)
                        }
                    }
                }
                override fun onEvent(event: GameEvent) = dispatch { it.onEvent(event) }
                private fun dispatch(immediate: Boolean = false, action: (GameUi) -> Unit) {
                    val delivery = Runnable {
                        // 已排队的旧订阅事件不能泄漏到新 UI。
                        if (generation == attachedGeneration && current === ui) action(ui)
                    }
                    if (immediate) delivery.run() else host.post(delivery)
                }
            }
            subscription = client.subscribe(listener)
            listener.onSnapshot(client.snapshot())
            if (paused) ui.pause()
        } catch (failure: Throwable) {
            if (current === ui) {
                try { detach() } catch (closeFailure: Throwable) { failure.addSuppressed(closeFailure) }
            } else {
                try { ui.close() } catch (closeFailure: Throwable) { failure.addSuppressed(closeFailure) }
            }
            throw failure
        }
    }

    /**
     * 将窗口尺寸转交给当前界面；没有绑定界面时无操作。
     * @param width 宿主窗口宽度，像素
     * @param height 宿主窗口高度，像素
     */
    fun resize(width: Int, height: Int) { current?.resize(width, height) }
    /**
     * 在非暂停状态绘制当前界面，宿主负责保持有效的渲染上下文。
     * @param deltaSeconds 当前帧时长，秒
     */
    fun render(deltaSeconds: Float) { if (!paused) current?.render(deltaSeconds) }
    /**
     * 把输入交给未暂停的当前界面。
     * @param event 宿主输入事件，坐标原点在左上角
     * @return 界面消费事件时为 true；未绑定或暂停时为 false
     */
    fun input(event: UiInput): Boolean = !paused && current?.input(event) == true
    /**
     * 先标记暂停再通知当前界面；重复调用不重复通知，回调失败也保持暂停状态。
     * 暂停期间保留业务订阅及快照通知，但不转交绘制和输入。
     */
    fun pause() { if (!paused) { paused = true; current?.pause() } }
    /**
     * 先解除暂停再通知当前界面；未暂停时无操作，回调失败也保持已恢复状态。
     */
    fun resume() { if (paused) { paused = false; current?.resume() } }
    /**
     * 退订并关闭当前 UI，使已排队的旧订阅事件失效；不关闭业务客户端。
     */
    override fun close() = detach()

    private fun detach() {
        generation++
        val oldSubscription = subscription
        val oldUi = current
        subscription = null
        current = null
        try { oldSubscription?.close() } finally { oldUi?.close() }
    }
}
