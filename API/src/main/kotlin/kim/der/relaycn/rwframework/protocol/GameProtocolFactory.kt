package kim.der.relaycn.rwframework.protocol

import kim.der.relaycn.rwframework.plugin.PluginServices

interface GameProtocolFactory {
    val id: String
    val preferred: Boolean get() = false
    fun create(services: PluginServices): GameProtocol
}
