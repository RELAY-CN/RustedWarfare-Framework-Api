package kim.der.relaycn.rwframework.ui

/**
 * 一个可展示和提交的设置项，值统一按字符串传输。
 *
 * @property id 设置的稳定标识，插件贡献须使用插件 ID 加点号前缀
 * @property title 用户可见名称
 * @property value 当前值；格式与校验由设置提供方按 kind 定义
 * @property kind 控件和值的类别
 * @property choices CHOICE 类型允许提交的选项文本，其他类型通常为空
 */
data class GameSetting(
    val id: String,
    val title: String,
    val value: String,
    val kind: SettingKind,
    val choices: List<String> = emptyList()
)
