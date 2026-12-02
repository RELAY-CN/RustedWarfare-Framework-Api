package kim.der.relaycn.rwframework.plugin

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
