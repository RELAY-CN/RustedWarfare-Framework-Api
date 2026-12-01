package kim.der.relaycn.rwframework.desktop

import kim.der.relaycn.asm.api.annotation.AsmMixin
import kim.der.relaycn.asm.api.annotation.At
import kim.der.relaycn.asm.api.annotation.InjectionPoint
import kim.der.relaycn.asm.api.annotation.Redirect

@AsmMixin("com/LibRocket")
object MenuRenderMixin {
    @JvmStatic
    @Redirect(method = "postUpdate()V", at = At(InjectionPoint.INVOKE, target = "com/LibRocket.render()V"),
        require = 1, allow = 1)
    fun renderVisibleUi(rocket: Any) = menu.renderVisibleUi(rocket)
}
