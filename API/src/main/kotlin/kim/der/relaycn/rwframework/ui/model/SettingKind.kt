package kim.der.relaycn.rwframework.ui

/**
 * 设置编辑控件的类别，所有值通过 [GameSetting.value] 以字符串传递。
 */
enum class SettingKind {
    /** 布尔开关，值使用 true 或 false。 */
    BOOLEAN,
    /** 自由文本，约束由提供方校验。 */
    TEXT,
    /** 数字文本，格式和范围由提供方校验。 */
    NUMBER,
    /** 从 [GameSetting.choices] 中选择一个值。 */
    CHOICE
}
