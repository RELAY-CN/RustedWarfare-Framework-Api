package kim.der.relaycn.rwframework.ui

/** 展示后端只依赖公共业务契约。所有生命周期和输入调用均发生于宿主渲染线程。 */
interface GameUi : AutoCloseable {
    val showsGameBackground: Boolean get() = false
    fun attach(client: GameClient, host: UiHost)
    fun onSnapshot(snapshot: GameSnapshot)
    fun onEvent(event: GameEvent)
    fun resize(width: Int, height: Int)
    fun render(deltaSeconds: Float)
    fun input(event: UiInput): Boolean
    fun pause()
    fun resume()
    override fun close()
}
