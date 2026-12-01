package kim.der.relaycn.rwframework.desktop

import kim.der.relaycn.asm.api.annotation.AsmMixin
import kim.der.relaycn.asm.api.annotation.At
import kim.der.relaycn.asm.api.annotation.InjectionPoint
import kim.der.relaycn.asm.api.annotation.Redirect

/** 选择桌面菜单补丁的后端负责处理原版对象，框架无需在编译时加载游戏。 */
interface DesktopMenuBackend {
    fun focusedChild(element: Any): Any?
    fun renderVisibleUi(rocket: Any)
    fun openDocument(rocket: Any, path: String?, metadata: HashMap<*, *>?): Any?
    fun setChecked(element: Any, attribute: String, value: String?)
}

private val menu: DesktopMenuBackend get() = DesktopHooks.backend as DesktopMenuBackend

@AsmMixin("com/Element")
object FocusMixin {
    @JvmStatic
    @Redirect(method = "getTopLevelFocusedElement()Lcom/Element;",
        at = At(InjectionPoint.INVOKE, target = "com/Element.getTopLevelFocusedElement()Lcom/Element;"),
        require = 1, allow = 1)
    fun focusedChild(element: Any): Any? = menu.focusedChild(element)
}

@AsmMixin("com/LibRocket")
object MenuRenderMixin {
    @JvmStatic
    @Redirect(method = "postUpdate()V", at = At(InjectionPoint.INVOKE, target = "com/LibRocket.render()V"),
        require = 1, allow = 1)
    fun renderVisibleUi(rocket: Any) = menu.renderVisibleUi(rocket)
}

@AsmMixin("com/corrodinggames/librocket/scripts/Root")
object SettingsMixin {
    @JvmStatic
    @Redirect(method = "open(Ljava/lang/String;Ljava/lang/Object;)V",
        at = At(InjectionPoint.INVOKE, target = "com/corrodinggames/librocket/b.setDocument(Ljava/lang/String;Ljava/util/HashMap;)Lcom/ElementDocument;"),
        require = 1, allow = 1)
    fun openDocument(rocket: Any, path: String?, metadata: HashMap<*, *>?): Any? =
        menu.openDocument(rocket, path, metadata)

    @JvmStatic
    @Redirect(method = "loadSettings()V",
        at = At(InjectionPoint.INVOKE, target = "com/Element.setAttribute(Ljava/lang/String;Ljava/lang/String;)V", args = ["ldc=checked"]),
        require = 2, allow = 2)
    fun setChecked(element: Any, attribute: String, value: String?) = menu.setChecked(element, attribute, value)
}
