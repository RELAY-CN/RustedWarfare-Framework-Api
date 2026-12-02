package kim.der.relaycn.rwframework.plugin

/** 原生设置与插件设置在同一宿主线程事务内保存，禁止跨异步命令拆分提交。 */
interface GameSettings {
    fun prepareSettings(values: Map<String, String>): SettingsTransaction
}
