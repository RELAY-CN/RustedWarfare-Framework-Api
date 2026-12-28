package kim.der.relaycn.rwframework.plugin

import kim.der.relaycn.rwframework.ui.*
import java.util.concurrent.CopyOnWriteArrayList

/** 所有 UI 共用设置贡献，保存完全在一次宿主调用内完成，不留下跨帧事务。 */
class PluginGameClient internal constructor(
    private val delegate: GameClient,
    private val host: UiHost,
    private val providers: List<PluginSettings>,
    private val gameSettings: GameSettings? = delegate as? GameSettings,
    private val release: () -> Unit
) : GameClient, GameContent, AutoCloseable {
    private val thread = Thread.currentThread()
    private val listeners = CopyOnWriteArrayList<GameListener>()
    @Volatile private var closed = false
    private val subscription = delegate.subscribe(object : GameListener {
        override fun onSnapshot(snapshot: GameSnapshot) {
            val recipients = listeners.toList()
            if (closed || recipients.isEmpty()) return
            // 引擎在绘制前刷新阶段，宿主线程上的通知必须赶上本帧。
            if (Thread.currentThread() === thread) publish(recipients)
            else host.post(Runnable { if (!closed) publish(recipients) })
        }
        override fun onEvent(event: GameEvent) {
            val recipients = listeners.toList()
            host.post(Runnable { if (!closed) recipients.filter { it in listeners }.forEach { it.onEvent(event) } })
        }
    })

    /**
     * 合并原生与插件设置，每次读取都会重新调用各设置提供方。
     *
     * @return 保留原生业务状态并追加插件设置的快照
     * @throws IllegalStateException 原生与插件设置中存在重复 ID
     */
    override fun snapshot(): GameSnapshot {
        val base = delegate.snapshot()
        val settings = base.settings + providers.flatMap { it.snapshot() }
        check(settings.map { it.id }.toSet().size == settings.size) { "Plugin and game setting IDs collide" }
        return base.copy(settings = settings)
    }
    /**
     * 读取委托客户端的内容能力。
     *
     * @return 委托提供的内容快照；未实现 [GameContent] 时返回空快照
     */
    override fun content(): GameContentSnapshot = (delegate as? GameContent)?.content() ?: GameContentSnapshot()

    /**
     * 将内容请求投递到宿主，执行时重新检查关闭状态与可用能力。
     *
     * @param request 待执行的内容操作
     * @param completion 关闭或能力不支持时接收 Rejected；其余情况交由委托客户端完成
     */
    override fun request(request: GameContentRequest, completion: (GameContentResult) -> Unit) = host.post(Runnable {
        if (closed) {
            completion(GameContentResult.Rejected("客户端已关闭"))
            return@Runnable
        }
        val service = delegate as? GameContent
        if (service == null || request.capability !in service.content().capabilities) {
            completion(GameContentResult.Rejected("当前宿主不支持此操作"))
            return@Runnable
        }
        service.request(request, completion)
    })

    /**
     * 订阅装饰后的快照与事件，不在注册时同步推送初始快照。
     *
     * 已入队事件只发给当时已订阅且执行时仍在列表中的监听器。
     *
     * @param listener 接收宿主线程回调的监听器
     * @return 关闭后移除该监听器的订阅句柄
     * @throws IllegalStateException 装饰客户端已关闭
     */
    override fun subscribe(listener: GameListener): Subscription {
        check(!closed)
        listeners.add(listener)
        return Subscription { listeners.remove(listener) }
    }
    /**
     * 投递命令；设置保存于一次宿主调用内完成原生与插件事务。
     *
     * 设置阶段的 Exception 转为 Rejected，Error 继续传播；仅清理失败仍返回 Success，
     * 并尝试发布诊断事件。发布快照或通知失败时仍调用 completion，然后向宿主传播异常。
     *
     * @param command 设置命令在此协调，其他命令转发给委托客户端
     * @param completion 执行时已关闭则接收 Rejected；设置操作结束时接收保存结果
     */
    override fun submit(command: GameCommand, completion: (CommandResult) -> Unit) = host.post(Runnable {
        if (closed) { completion(CommandResult.Rejected("客户端已关闭")); return@Runnable }
        if (command !is GameCommand.ApplySettings) { delegate.submit(command, completion); return@Runnable }
        var cleanupFailure: Throwable? = null
        val result = try { cleanupFailure = save(command.values); CommandResult.Success } catch (failure: Exception) {
            CommandResult.Rejected((failure.message ?: failure.toString()) +
                failure.suppressed.joinToString(prefix = if (failure.suppressed.isEmpty()) "" else "; ") { it.toString() })
        }
        // 通知失败不能吞掉命令完成；异常仍向宿主暴露。
        try {
            publish(listeners.toList())
            cleanupFailure?.let { failure ->
                val event = GameEvent.Notice("设置已保存", "资源清理失败: $failure" + failure.suppressed.joinToString { it.toString() })
                listeners.forEach { it.onEvent(event) }
            }
        } finally { completion(result) }
    })

    private fun save(values: Map<String, String>): Throwable? {
        val prepared = mutableListOf<SettingsTransaction>()
        val baseIds = delegate.snapshot().settings.map { it.id }.toSet()
        try {
            val allIds = snapshot().settings.map { it.id }.toSet()
            require(values.keys.all { it in allIds }) { "包含不支持的设置" }
            val baseChanges = values.filterKeys { it in baseIds }
            if (baseChanges.isNotEmpty()) prepared.add(checkNotNull(gameSettings) { "宿主不支持事务设置" }.prepareSettings(baseChanges))
            providers.forEach { provider ->
                val ids = provider.snapshot().map { it.id }.toSet()
                val changes = values.filterKeys { it in ids }
                if (changes.isNotEmpty()) prepared.add(provider.prepare(changes))
            }
        } catch (failure: Throwable) {
            prepared.asReversed().forEach { try { it.close() } catch (error: Throwable) { failure.addSuppressed(error) } }
            throw failure
        }
        return SettingsTransactions.commit(prepared)
    }
    private fun publish(recipients: List<GameListener>) {
        val state = snapshot()
        recipients.filter { it in listeners }.forEach { it.onSnapshot(state) }
    }
    /**
     * 停止订阅并释放设置插件的使用租约，委托客户端仍由宿主管理。
     *
     * 首次关闭必须在构造线程执行；重复关闭无操作。订阅清理失败时仍清空监听器并释放租约。
     *
     * @throws IllegalStateException 尚未关闭且调用线程不是构造线程
     */
    override fun close() {
        if (closed) return
        check(Thread.currentThread() === thread) { "Plugin operation must run on the host thread" }
        closed = true
        try { subscription.close() } finally { listeners.clear(); release() }
    }
}
