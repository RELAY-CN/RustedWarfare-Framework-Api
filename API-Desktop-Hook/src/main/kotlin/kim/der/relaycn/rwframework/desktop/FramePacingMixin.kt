package kim.der.relaycn.rwframework.desktop

import kim.der.relaycn.asm.api.annotation.AsmMixin
import kim.der.relaycn.asm.api.annotation.At
import kim.der.relaycn.asm.api.annotation.InjectionPoint
import kim.der.relaycn.asm.api.annotation.WrapWithCondition

interface AfterSwapFrameLimiter {
    fun limitAfterSwap(fps: Int)
}

@AsmMixin("com/corrodinggames/rts/java/b")
object FramePacingMixin {
    @JvmStatic
    @WrapWithCondition(
        method = "updateAndRender(I)V",
        at = At(InjectionPoint.INVOKE, target = "org/lwjgl/opengl/Display.sync(I)V"),
        require = 1, allow = 1,
    )
    fun useOriginalSync(fps: Int): Boolean {
        // 原版宿主在此限帧；管理交换缓冲时机的后端可将等待移到交换之后。
        val limiter = DesktopHooks.backend as? AfterSwapFrameLimiter ?: return true
        limiter.limitAfterSwap(fps)
        return false
    }
}
