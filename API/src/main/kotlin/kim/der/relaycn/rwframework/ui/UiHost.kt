package kim.der.relaycn.rwframework.ui

/**
 * 提供窗口尺寸、渲染线程调度和平台交互，不暴露引擎对象。
 */
interface UiHost {
    /**
     * 窗口宽度，使用与 UiInput 坐标相同的像素单位。
     */
    val width: Int
    /**
     * 窗口高度，使用与 UiInput 坐标相同的像素单位。
     */
    val height: Int
    /**
     * 宿主提供的界面密度缩放值。
     */
    val density: Float
    /**
     * 将动作送入宿主渲染线程。
     *
     * @param action 要在渲染线程执行的操作
     */
    fun post(action: Runnable)
    /**
     * 请求平台文本输入；调用方应处理界面关闭后的迟到结果。
     *
     * @param title 对话框标题
     * @param initialText 初始文本
     * @param completed 输入结果，取消时为 null；显示更新需按宿主线程约定调度
     */
    fun requestTextInput(title: String, initialText: String, completed: (String?) -> Unit)
    /**
     * 请求宿主退出，由宿主决定退出流程及资源释放顺序。
     */
    fun requestExit()
}
