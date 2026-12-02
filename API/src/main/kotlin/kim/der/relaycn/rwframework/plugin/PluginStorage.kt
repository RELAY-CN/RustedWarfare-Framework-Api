package kim.der.relaycn.rwframework.plugin

/** 插件持久设置；键使用插件 ID 前缀，write 返回时应已持久化。 */
interface PluginStorage {
    fun read(key: String): String?
    fun write(values: Map<String, String>)
}
