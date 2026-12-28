package kim.der.relaycn.rwframework

/** 宿主在创建窗口和游戏资源前选择渲染方式。选择属于宿主实例，可在同一进程内并存。 */
interface GameRenderer {
    /** 有图形上下文的宿主由 [GameGL] 提供后端。关闭时为 null，宿主须跳过图形初始化和每帧绘制。 */
    val backend: RenderBackend?

    /** 无头画布可直接实现此接口。访问它不会初始化 [GameGL] 或查询平台服务。 */
    interface Disabled : GameRenderer {
        override val backend: RenderBackend? get() = null
    }
}
