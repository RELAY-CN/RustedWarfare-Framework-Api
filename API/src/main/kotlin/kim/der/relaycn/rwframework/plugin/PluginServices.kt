package kim.der.relaycn.rwframework.plugin

/** 服务按接口显式提供；缺少必需的平台能力时立即报错。 */
class PluginServices(services: Map<Class<*>, Any>) {
    private val values = services.toMap()
    init { values.forEach { (type, value) -> require(type.isInstance(value)) { "Service does not implement ${type.name}" } } }
    fun <T : Any> require(type: Class<T>): T = type.cast(checkNotNull(values[type]) { "Required service is unavailable: ${type.name}" })
    fun <T : Any> find(type: Class<T>): T? = values[type]?.let(type::cast)
}
