package kim.der.relaycn.rwframework.ui

/** 展示后端只依赖公共业务契约。所有生命周期和输入调用均发生于宿主渲染线程。 */
interface GameUi : AutoCloseable {
    /**
     * 是否需要宿主同时显示游戏画面背景。
     */
    val showsGameBackground: Boolean get() = false
    /**
     * 绑定业务客户端和平台宿主，在后续 resize 与首个快照之前调用。
     *
     * @param client 借用的业务客户端；关闭 UI 不应隐含关闭游戏连接
     * @param host 平台交互与渲染线程调度入口
     */
    fun attach(client: GameClient, host: UiHost)
    /**
     * 接收可用于完整刷新展示的快照。
     *
     * @param snapshot 当前业务状态
     */
    fun onSnapshot(snapshot: GameSnapshot)
    /**
     * 接收聊天、提示等业务事件。
     *
     * @param event 本次事件
     */
    fun onEvent(event: GameEvent)
    /**
     * 更新窗口尺寸。
     *
     * @param width 宿主窗口宽度，像素
     * @param height 宿主窗口高度，像素
     */
    fun resize(width: Int, height: Int)
    /**
     * 绘制当前界面。
     *
     * @param deltaSeconds 本帧时间步长，秒
     */
    fun render(deltaSeconds: Float)
    /**
     * 处理宿主输入，坐标原点在左上角，键码采用 Android/libGDX 公共键码。
     *
     * @param event 本次输入
     * @return true 表示已消费，宿主可据此阻止继续传给游戏
     */
    fun input(event: UiInput): Boolean
    /**
     * 通知界面暂停；Controller 暂停绘制和输入，但仍保留业务订阅。
     */
    fun pause()
    /**
     * 恢复界面，后续绘制与输入继续由宿主调用。
     */
    fun resume()
    /**
     * 释放界面拥有的订阅及图形资源；调用发生于渲染线程。
     */
    override fun close()
}
