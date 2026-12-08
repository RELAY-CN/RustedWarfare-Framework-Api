package kim.der.relaycn.rwframework.plugin

/**
 * 按显式注册的接口类型查找宿主服务。
 *
 * 构造时复制映射，但服务实例仍由宿主管理；本对象不关闭服务，也不保证服务自身线程安全。
 *
 * @param services 以精确 Class 对象为键的服务实例映射
 * @throws IllegalArgumentException 任一实例不满足对应类型
 */
class PluginServices(services: Map<Class<*>, Any>) {
    private val values = services.toMap()
    init { values.forEach { (type, value) -> require(type.isInstance(value)) { "Service does not implement ${type.name}" } } }
    /**
     * 查找必需服务；不会遍历父类或自动匹配实现接口。
     *
     * @param T 服务的接口或类类型
     * @param type 注册时使用的精确类型键
     * @return 宿主提供的共享服务实例
     * @throws IllegalStateException 未注册该类型
     */
    fun <T : Any> require(type: Class<T>): T = type.cast(checkNotNull(values[type]) { "Required service is unavailable: ${type.name}" })
    /**
     * 查找可选服务；缺失时由调用方决定是否禁用对应能力。
     *
     * @param T 服务的接口或类类型
     * @param type 注册时使用的精确类型键
     * @return 共享服务实例；未注册该精确类型时为 null
     */
    fun <T : Any> find(type: Class<T>): T? = values[type]?.let(type::cast)
}
