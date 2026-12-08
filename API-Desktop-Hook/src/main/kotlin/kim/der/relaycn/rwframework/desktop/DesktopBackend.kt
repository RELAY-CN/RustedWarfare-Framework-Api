package kim.der.relaycn.rwframework.desktop

import kim.der.relaycn.rwframework.RenderBackend

/** 原版游戏传入正在处理的 UI、音频和纹理对象，具体类型由桌面适配层解析。 */
interface DesktopBackend : RenderBackend {
    /**
     * 在原桌面 main 开头初始化平台适配，此时不能假定图形上下文已经创建。
     */
    fun initialize()
    /**
     * 在原音频包装流的 close 结束处补充释放底层流，运行于原调用线程。
     *
     * @param stream 正在关闭的 ThreadedWrappingAudioInputStream 实例，后端按原版布局解析
     */
    fun closeAudioStreams(stream: Any)
    /**
     * 在文档加载回调末尾为聊天输入准备字体状态。
     *
     * @param rocket 当前原版 CommonLibRocket 实例；由后端判断是否为聊天文档
     */
    fun prepareChatFont(rocket: Any)
    /**
     * 在原版 UI postUpdate 开头同步输入法状态，不另行调度线程。
     *
     * @param rocket 正在更新的 LibRocket 实例，文档与原生节点仍由原 UI 管理
     */
    fun updateIme(rocket: Any)
    /**
     * 登记纹理当前句柄，构造完成、替换句柄和重载完成后均可能调用。
     *
     * @param texture 当前 Slick TextureImpl 实例，后端应处理同一对象重复登记
     */
    fun trackTexture(texture: Any)
    /**
     * 处理纹理释放及缓存失效，原 release 方法由此回调替代。
     *
     * 后端可将原生销毁安排在安全时机；回调正常返回后补丁将 textureID 清零。
     *
     * @param texture 正在释放的 Slick TextureImpl 实例
     * @param cacheName 优先取缓存名、其次资源引用；两者皆缺失时为 null
     */
    fun releaseTexture(texture: Any, cacheName: String?)
}
