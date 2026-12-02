package kim.der.relaycn.rwframework.plugin

import kim.der.relaycn.rwframework.ui.GameSetting

/** ID 必须以插件 ID 加点号开头；prepare 不改变状态，失败时 close 释放预备资源。 */
interface PluginSettings {
    fun snapshot(): List<GameSetting>
    fun prepare(values: Map<String, String>): SettingsTransaction
}
