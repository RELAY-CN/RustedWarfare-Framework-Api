package kim.der.relaycn.rwframework.ui

interface UiHost {
    val width: Int
    val height: Int
    val density: Float
    fun post(action: Runnable)
    fun requestTextInput(title: String, initialText: String, completed: (String?) -> Unit)
    fun requestExit()
}
