package kim.der.relaycn.rwframework.ui

data class GameSetting(
    val id: String,
    val title: String,
    val value: String,
    val kind: SettingKind,
    val choices: List<String> = emptyList()
)
