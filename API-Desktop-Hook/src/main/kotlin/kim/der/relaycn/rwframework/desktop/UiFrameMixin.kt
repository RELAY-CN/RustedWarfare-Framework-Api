package kim.der.relaycn.rwframework.desktop

import kim.der.relaycn.asm.api.annotation.AsmInject
import kim.der.relaycn.asm.api.annotation.AsmMixin
import kim.der.relaycn.asm.api.annotation.InjectionPoint

/**
 * 在原版 UI 每次 postUpdate 前同步平台输入法。
 */
@AsmMixin("com/LibRocket")
class UiFrameMixin {
    /**
     * 以内联后的原 LibRocket 实例调用后端，保持原 UI 更新线程。
     */
    @AsmInject(method = "postUpdate()V", target = InjectionPoint.HEAD, inline = true, require = 1, allow = 1)
    fun updateIme() = DesktopHooks.backend.updateIme(this)
}
