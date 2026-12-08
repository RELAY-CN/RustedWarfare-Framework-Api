package kim.der.relaycn.rwframework.desktop

import kim.der.relaycn.asm.api.annotation.AsmMixin
import kim.der.relaycn.asm.api.annotation.At
import kim.der.relaycn.asm.api.annotation.InjectionPoint
import kim.der.relaycn.asm.api.annotation.WrapWithCondition

/**
 * 根据后端能力决定由原版 Display.sync 还是后端负责限帧。
 */
@AsmMixin(DesktopTargets.SlickGameContainer)
object FramePacingMixin {
    /**
     * 在原限帧调用处选择执行路径，不支持扩展能力时保留原调用。
     *
     * @param fps 原版目标帧率
     * @return true 表示继续调用 Display.sync；false 表示限帧已交给后端
     */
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
