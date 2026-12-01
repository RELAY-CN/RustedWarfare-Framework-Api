package kim.der.relaycn.rwframework.ui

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
