package kim.der.relaycn.rwframework.desktop

import kim.der.relaycn.asm.api.annotation.AsmInject
import kim.der.relaycn.asm.api.annotation.AsmMixin
import kim.der.relaycn.asm.api.annotation.InjectionPoint

/**
 * 在 Devil 映射出的桌面启动 main 开头装入平台初始化回调。
 */
@AsmMixin(DesktopTargets.DesktopLauncher)
object StartupMixin {
    /**
     * 进入原桌面 main 时初始化后端，异常直接阻止启动流程继续。
     */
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
