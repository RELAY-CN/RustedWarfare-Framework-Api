package kim.der.relaycn.rwframework.desktop

import kim.der.relaycn.asm.api.annotation.AsmInject
import kim.der.relaycn.asm.api.annotation.AsmMixin
import kim.der.relaycn.asm.api.annotation.InjectionPoint

@AsmMixin("com/LibRocket")
class UiFrameMixin {
    @AsmInject(method = "postUpdate()V", target = InjectionPoint.HEAD, inline = true, require = 1, allow = 1)
    fun updateIme() = DesktopHooks.backend.updateIme(this)
}
