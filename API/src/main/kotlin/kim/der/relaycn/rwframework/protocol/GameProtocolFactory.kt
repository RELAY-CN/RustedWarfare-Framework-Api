package kim.der.relaycn.rwframework.protocol

import kim.der.relaycn.rwframework.plugin.PluginServices

/**
 * 创建由宿主驱动并关闭的协议实例，服务通过 PluginServices 获取。
 */
interface GameProtocolFactory {
    /**
     * 稳定且非空的协议 ID；PluginManager 注册时校验唯一性。
     */
    val id: String
    /**
     * 是否声明为优先协议；多个优先候选不能自动推断唯一结果。
     */
    val preferred: Boolean get() = false
    /**
     * 创建新的协议会话，平台服务是否齐备由具体实现校验。
     *
     * @param services 宿主发布的服务集合
     * @return 由宿主持有并负责关闭的协议实例
     */
    fun create(services: PluginServices): GameProtocol
}
