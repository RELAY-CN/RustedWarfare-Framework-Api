package kim.der.relaycn.rwframework.plugin

import kim.der.relaycn.rwframework.protocol.GameProtocolFactory
import kim.der.relaycn.rwframework.ui.GameUiFactory

/**
 * 插件加载回调期间的贡献注册入口。
 *
 * PluginManager 实现限定在管理器的构造线程使用；load 返回后上下文不能再注册贡献。
 */
interface PluginContext {
    /**
     * 借用宿主服务；生命周期由发布服务的宿主管理。
     */
    val services: PluginServices
    /**
     * 登记本插件的 UI 工厂。
     *
     * @param factory ID 非空且在已加载插件及本次注册中唯一的工厂
     * @throws IllegalArgumentException ID 为空或重复
     * @throws IllegalStateException 不在加载回调期间或使用了错误线程
     */
    fun registerUi(factory: GameUiFactory)
    /**
     * 登记本插件的设置贡献，并立即读取快照检查命名空间。
     *
     * @param settings 非空设置集合，ID 以插件 ID 加点号开头，且全局唯一
     * @throws IllegalArgumentException 设置为空、越出插件命名空间或 ID 重复
     * @throws IllegalStateException 不在加载回调期间或使用了错误线程
     */
    fun registerSettings(settings: PluginSettings)
    /**
     * 登记本插件的协议工厂。
     *
     * @param factory ID 非空且在已加载插件及本次注册中唯一的工厂
     * @throws IllegalArgumentException ID 为空或重复
     * @throws IllegalStateException 不在加载回调期间或使用了错误线程
     */
    fun registerProtocol(factory: GameProtocolFactory)
}
