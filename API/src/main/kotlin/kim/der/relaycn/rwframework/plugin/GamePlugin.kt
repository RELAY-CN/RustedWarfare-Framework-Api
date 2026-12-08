package kim.der.relaycn.rwframework.plugin

/** 插件与所有贡献均在宿主线程创建、调用和关闭，load 失败也会调用 close。 */
interface GamePlugin : AutoCloseable {
    /**
     * 插件的稳定身份；必须与静态声明一致，加载期间不得改变。
     */
    val descriptor: PluginDescriptor
    /**
     * 在宿主线程获取资源并注册本插件的贡献。
     *
     * 注册窗口仅覆盖本次调用；抛出异常时管理器回滚本批注册并调用本实例的 [close]。
     *
     * @param context 当前加载期间可用的注册入口及宿主服务
     */
    fun load(context: PluginContext)
    /**
     * 在宿主线程释放插件资源；须能处理 [load] 仅完成部分初始化的情况，默认无操作。
     */
    override fun close() {}
}
