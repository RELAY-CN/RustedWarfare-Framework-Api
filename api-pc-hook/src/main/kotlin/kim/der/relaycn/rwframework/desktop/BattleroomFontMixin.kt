package kim.der.relaycn.rwframework.desktop

import kim.der.relaycn.asm.api.annotation.AsmInject
import kim.der.relaycn.asm.api.annotation.AsmMixin
import kim.der.relaycn.asm.api.annotation.InjectionPoint

@AsmMixin("com/corrodinggames/librocket/b")
class BattleroomFontMixin {
    @AsmInject(
        method = "newDocumentLoaded(Lcom/ElementDocument;)V",
        target = InjectionPoint.TAIL,
        inline = true,
        require = 1,
        allow = 1,
    )
    fun prepareChatFont() = DesktopHooks.backend.prepareChatFont(this)
}
