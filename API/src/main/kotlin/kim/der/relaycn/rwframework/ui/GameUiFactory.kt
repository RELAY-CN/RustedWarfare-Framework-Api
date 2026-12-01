package kim.der.relaycn.rwframework.ui

/** 实现可使用 ServiceLoader 注册；业务接口不要求 UI 使用任何特定工具包。 */
interface GameUiFactory {
    val id: String
    fun create(): GameUi
}
