package kim.der.relaycn.rwframework.desktop

import kim.der.relaycn.asm.api.annotation.AsmMixin
import kim.der.relaycn.asm.api.annotation.At
import kim.der.relaycn.asm.api.annotation.InjectionPoint
import kim.der.relaycn.asm.api.annotation.Redirect

@AsmMixin("com/Element")
object FocusMixin {
    @JvmStatic
    @Redirect(method = "getTopLevelFocusedElement()Lcom/Element;",
        at = At(InjectionPoint.INVOKE, target = "com/Element.getTopLevelFocusedElement()Lcom/Element;"),
        require = 1, allow = 1)
    fun focusedChild(element: Any): Any? = menu.focusedChild(element)
}
