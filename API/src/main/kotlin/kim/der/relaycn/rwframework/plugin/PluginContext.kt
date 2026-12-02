package kim.der.relaycn.rwframework.plugin

import kim.der.relaycn.rwframework.protocol.GameProtocolFactory
import kim.der.relaycn.rwframework.ui.GameUiFactory

interface PluginContext {
    val services: PluginServices
    fun registerUi(factory: GameUiFactory)
    fun registerSettings(settings: PluginSettings)
    fun registerProtocol(factory: GameProtocolFactory)
}
