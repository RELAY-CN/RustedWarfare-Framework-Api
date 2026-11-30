package kim.der.relaycn.rwframework.desktop

import kim.der.relaycn.asm.api.annotation.AsmInject
import kim.der.relaycn.asm.api.annotation.AsmMixin
import kim.der.relaycn.asm.api.annotation.InjectionPoint

@AsmMixin("com/corrodinggames/rts/java/Main")
object StartupMixin {
    @JvmStatic
    @AsmInject(
        method = "main([Ljava/lang/String;)V",
        target = InjectionPoint.HEAD,
        inline = true,
        require = 1,
        allow = 1,
    )
    fun initialize() = DesktopHooks.backend.initialize()
}
