package kim.der.relaycn.rwframework.ui

/** 展示后端只依赖公共业务契约。所有生命周期和输入调用均发生于宿主渲染线程。 */
interface GameUi : AutoCloseable {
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

/** 实现可使用 ServiceLoader 注册；业务接口不要求 UI 使用任何特定工具包。 */
interface GameUiFactory {
    val id: String
    fun create(): GameUi
}

interface UiHost {
    val width: Int
    val height: Int
    val density: Float
    fun post(action: Runnable)
    fun requestTextInput(title: String, initialText: String, completed: (String?) -> Unit)
    fun requestExit()
}

/** keyCode 使用 Android/libGDX 公共键码；坐标原点位于窗口左上角。 */
sealed class UiInput {
    data class KeyDown(val keyCode: Int) : UiInput()
    data class KeyUp(val keyCode: Int) : UiInput()
    data class Character(val value: Char) : UiInput()
    data class PointerDown(val x: Int, val y: Int, val pointer: Int, val button: Int) : UiInput()
    data class PointerUp(val x: Int, val y: Int, val pointer: Int, val button: Int) : UiInput()
    data class PointerDrag(val x: Int, val y: Int, val pointer: Int) : UiInput()
    data class PointerMove(val x: Int, val y: Int) : UiInput()
    data class Scroll(val x: Float, val y: Float) : UiInput()
}
