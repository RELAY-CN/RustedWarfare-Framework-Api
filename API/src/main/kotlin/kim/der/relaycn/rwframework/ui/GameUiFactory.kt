package kim.der.relaycn.rwframework.ui

/**
 * 创建可替换界面的工厂，业务接口不限定 UI 工具包。
 *
 * 插件宿主通过 PluginContext 注册；ServiceLoader 仅适用于采用该发现机制的宿主，不能替代插件声明。
 */
interface GameUiFactory {
    /**
     * 宿主内稳定且唯一的 UI 标识，必须与插件声明中的 UI ID 一致。
     */
    val id: String
    /**
     * 在宿主线程创建尚未 attach 的新界面实例。
     *
     * @return 由调用方管理生命周期并最终关闭的界面；每次调用须提供独立实例
     */
    fun create(): GameUi
}
