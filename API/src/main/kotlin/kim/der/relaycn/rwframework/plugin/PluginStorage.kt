package kim.der.relaycn.rwframework.plugin

/** 插件持久设置；键使用插件 ID 前缀，write 返回时应已持久化。 */
interface PluginStorage {
    /**
     * 读取单个插件设置，存储错误由实现向调用方传播。
     *
     * @param key 以插件 ID 为前缀的设置键
     * @return 已保存的字符串；键不存在时为 null
     */
    fun read(key: String): String?
    /**
     * 保存所给键值，正常返回表示持久化已经完成。
     *
     * 接口不提供删除、自动重试或失败回滚；事务恢复由 [SettingsTransaction] 实现负责。
     *
     * @param values 本批要写入的键值，键使用插件 ID 前缀
     */
    fun write(values: Map<String, String>)
}
