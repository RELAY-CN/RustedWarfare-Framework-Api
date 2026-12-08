package kim.der.relaycn.rwframework.plugin

/**
 * 插件身份与加载依赖，用于声明预检及运行时一致性校验。
 *
 * @property id 2 至 96 位小写 ID，以字母开头，后续可含数字、点与连字符
 * @property version 非空白、至多 64 个字符的版本文本，不在此解析版本顺序
 * @property apiVersion 框架契约版本；受支持的版本由声明校验或管理器加载时检查
 * @property requires 必须先加载的插件 ID 集合；此处仅拒绝依赖自身，不解析依赖闭包
 * @throws IllegalArgumentException ID、版本格式无效或依赖自身
 */
data class PluginDescriptor(
    val id: String,
    val version: String,
    val apiVersion: Int = 1,
    val requires: Set<String> = emptySet()
) {
    init {
        require(id.matches(Regex("[a-z][a-z0-9.-]{1,95}"))) { "Invalid plugin ID: $id" }
        require(version.isNotBlank() && version.length <= 64)
        require(id !in requires) { "Plugin cannot depend on itself" }
    }
}
