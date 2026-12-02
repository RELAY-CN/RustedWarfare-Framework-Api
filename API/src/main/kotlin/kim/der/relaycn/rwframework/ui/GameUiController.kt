package kim.der.relaycn.rwframework.ui

/** 替换展示实例不关闭 GameClient，因此切换 UI 和 Surface 重建不会隐含断开房间。 */
class GameUiController(private val client: GameClient, private val host: UiHost) : AutoCloseable {
    private var current: GameUi? = null
    private var subscription: Subscription? = null
    private var generation = 0L
    private var paused = false
    val showsGameBackground: Boolean get() = current?.showsGameBackground == true

    fun replace(ui: GameUi) {
        require(ui !== current) { "UI is already attached" }
        try {
            detach()
            val attachedGeneration = generation
            ui.attach(client, host)
            current = ui
            ui.resize(host.width, host.height)
            subscription = client.subscribe(object : GameListener {
                override fun onSnapshot(snapshot: GameSnapshot) = dispatch { it.onSnapshot(snapshot) }
                override fun onEvent(event: GameEvent) = dispatch { it.onEvent(event) }
                private fun dispatch(action: (GameUi) -> Unit) {
                    host.post(Runnable {
                        // 已排队的旧订阅事件不能泄漏到新 UI。
                        if (generation == attachedGeneration && current === ui) action(ui)
                    })
                }
            })
            ui.onSnapshot(client.snapshot())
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

    fun resize(width: Int, height: Int) { current?.resize(width, height) }
    fun render(deltaSeconds: Float) { if (!paused) current?.render(deltaSeconds) }
    fun input(event: UiInput): Boolean = !paused && current?.input(event) == true
    fun pause() { if (!paused) { paused = true; current?.pause() } }
    fun resume() { if (paused) { paused = false; current?.resume() } }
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
