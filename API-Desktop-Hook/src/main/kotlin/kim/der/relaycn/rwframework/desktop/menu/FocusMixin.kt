package kim.der.relaycn.rwframework.desktop

import kim.der.relaycn.asm.api.annotation.AsmMixin
import kim.der.relaycn.asm.api.annotation.At
import kim.der.relaycn.asm.api.annotation.InjectionPoint
import kim.der.relaycn.asm.api.annotation.Redirect

/**
 * 把原元素树中的递归焦点查找交给菜单后端。
 */
@AsmMixin("com/Element")
object FocusMixin {
    /**
     * 转发一个子元素的焦点查询。
     *
     * @param element 原递归调用的 Element 接收者
     * @return 后端返回的焦点元素或 null
     */
    @JvmStatic
    @Redirect(method = "getTopLevelFocusedElement()Lcom/Element;",
        at = At(InjectionPoint.INVOKE, target = "com/Element.getTopLevelFocusedElement()Lcom/Element;"),
        require = 1, allow = 1)
    fun focusedChild(element: Any): Any? = menu.focusedChild(element)
}
