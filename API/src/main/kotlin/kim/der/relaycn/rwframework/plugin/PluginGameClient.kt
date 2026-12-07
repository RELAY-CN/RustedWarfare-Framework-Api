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
            host.post(Runnable { if (!closed) publish(recipients) })
        }
        override fun onEvent(event: GameEvent) {
            val recipients = listeners.toList()
            host.post(Runnable { if (!closed) recipients.filter { it in listeners }.forEach { it.onEvent(event) } })
        }
    })

    override fun snapshot(): GameSnapshot {
        val base = delegate.snapshot()
        val settings = base.settings + providers.flatMap { it.snapshot() }
        check(settings.map { it.id }.toSet().size == settings.size) { "Plugin and game setting IDs collide" }
        return base.copy(settings = settings)
    }
    override fun content(): GameContentSnapshot = (delegate as? GameContent)?.content() ?: GameContentSnapshot()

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

    override fun subscribe(listener: GameListener): Subscription {
        check(!closed)
        listeners.add(listener)
        return Subscription { listeners.remove(listener) }
    }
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
    override fun close() {
        if (closed) return
        check(Thread.currentThread() === thread) { "Plugin operation must run on the host thread" }
        closed = true
        try { subscription.close() } finally { listeners.clear(); release() }
    }
}
