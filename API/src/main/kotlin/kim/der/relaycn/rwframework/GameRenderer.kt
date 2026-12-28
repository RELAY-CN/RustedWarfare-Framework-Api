package kim.der.relaycn.rwframework

/** 宿主在创建窗口和游戏资源前选择渲染方式。选择属于宿主实例，可在同一进程内并存。 */
interface GameRenderer {
    /** 使用图形后端的宿主可通过此能力访问非空后端。 */
    interface WithBackend : GameRenderer {
        val backend: RenderBackend
    }

    /** 无渲染宿主实现此标记，不创建图形上下文或渲染资源。 */
    interface Disabled : GameRenderer
}
