package kim.der.relaycn.rwframework.plugin

/** 插件与所有贡献均在宿主线程创建、调用和关闭，load 失败也会调用 close。 */
interface GamePlugin : AutoCloseable {
    val descriptor: PluginDescriptor
    fun load(context: PluginContext)
    override fun close() {}
}
