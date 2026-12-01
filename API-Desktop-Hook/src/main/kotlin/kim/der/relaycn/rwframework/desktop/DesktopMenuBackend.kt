package kim.der.relaycn.rwframework.desktop

/** 选择桌面菜单补丁的后端负责处理原版对象，框架无需在编译时加载游戏。 */
interface DesktopMenuBackend {
    fun focusedChild(element: Any): Any?
    fun renderVisibleUi(rocket: Any)
    fun openDocument(rocket: Any, path: String?, metadata: HashMap<*, *>?): Any?
    fun setChecked(element: Any, attribute: String, value: String?)
}

internal val menu: DesktopMenuBackend get() = DesktopHooks.backend as DesktopMenuBackend
