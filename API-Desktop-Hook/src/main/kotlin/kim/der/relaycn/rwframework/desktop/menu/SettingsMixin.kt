package kim.der.relaycn.rwframework.desktop

import kim.der.relaycn.asm.api.annotation.AsmMixin
import kim.der.relaycn.asm.api.annotation.At
import kim.der.relaycn.asm.api.annotation.InjectionPoint
import kim.der.relaycn.asm.api.annotation.Redirect

@AsmMixin("com/corrodinggames/librocket/scripts/Root")
object SettingsMixin {
    @JvmStatic
    @Redirect(method = "open(Ljava/lang/String;Ljava/lang/Object;)V",
        at = At(InjectionPoint.INVOKE, target = DesktopTargets.CommonLibRocket +
            ".setDocument(Ljava/lang/String;Ljava/util/HashMap;)Lcom/ElementDocument;"),
        require = 1, allow = 1)
    fun openDocument(rocket: Any, path: String?, metadata: HashMap<*, *>?): Any? =
        menu.openDocument(rocket, path, metadata)

    @JvmStatic
    @Redirect(method = "loadSettings()V",
        at = At(InjectionPoint.INVOKE, target = "com/Element.setAttribute(Ljava/lang/String;Ljava/lang/String;)V", args = ["ldc=checked"]),
        require = 2, allow = 2)
    fun setChecked(element: Any, attribute: String, value: String?) = menu.setChecked(element, attribute, value)
}
