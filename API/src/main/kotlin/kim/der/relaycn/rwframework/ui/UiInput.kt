package kim.der.relaycn.rwframework.ui

/** keyCode 使用 Android/libGDX 公共键码；坐标原点位于窗口左上角。 */
sealed class UiInput {
    /**
     * 按键按下。
     *
     * @property keyCode Android/libGDX 公共键码
     */
    data class KeyDown(val keyCode: Int) : UiInput()
    /**
     * 按键释放。
     *
     * @property keyCode Android/libGDX 公共键码
     */
    data class KeyUp(val keyCode: Int) : UiInput()
    /**
     * 文本字符输入，与物理按键事件分开传递。
     *
     * @property value 本次输入的 UTF-16 字符单元
     */
    data class Character(val value: Char) : UiInput()
    /**
     * 指针或触点按下。
     *
     * @property x 窗口左上角起算的横坐标
     * @property y 窗口左上角起算的纵坐标
     * @property pointer 宿主分配的触点索引
     * @property button 宿主输入后端的按钮编号
     */
    data class PointerDown(val x: Int, val y: Int, val pointer: Int, val button: Int) : UiInput()
    /**
     * 指针或触点释放。
     *
     * @property x 窗口左上角起算的横坐标
     * @property y 窗口左上角起算的纵坐标
     * @property pointer 对应按下事件的触点索引
     * @property button 宿主输入后端的按钮编号
     */
    data class PointerUp(val x: Int, val y: Int, val pointer: Int, val button: Int) : UiInput()
    /**
     * 已按下指针的拖动。
     *
     * @property x 当前横坐标，原点在窗口左上角
     * @property y 当前纵坐标，原点在窗口左上角
     * @property pointer 正在移动的触点索引
     */
    data class PointerDrag(val x: Int, val y: Int, val pointer: Int) : UiInput()
    /**
     * 未按下按钮时的指针移动。
     *
     * @property x 当前横坐标，原点在窗口左上角
     * @property y 当前纵坐标，原点在窗口左上角
     */
    data class PointerMove(val x: Int, val y: Int) : UiInput()
    /**
     * 滚轮或滚动手势的增量，不表示指针位置。
     *
     * @property x 水平方向滚动量，沿用宿主输入后端的方向与单位
     * @property y 垂直方向滚动量，沿用宿主输入后端的方向与单位
     */
    data class Scroll(val x: Float, val y: Float) : UiInput()
}
