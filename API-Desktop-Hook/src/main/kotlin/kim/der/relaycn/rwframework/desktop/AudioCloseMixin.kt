package kim.der.relaycn.rwframework.desktop

import kim.der.relaycn.asm.api.annotation.AsmInject
import kim.der.relaycn.asm.api.annotation.AsmMixin
import kim.der.relaycn.asm.api.annotation.InjectionPoint
import kim.der.relaycn.asm.api.annotation.VolatileField

/**
 * 为原版音频包装流补充可见性标记和关闭底层流的回调。
 */
@AsmMixin("com/corrodinggames/rts/java/audio/lwjgl/ThreadedWrappingAudioInputStream")
class AudioCloseMixin {
    /**
     * 映射原关闭标记，将其设为 volatile 以向音频工作线程发布关闭状态。
     */
    @field:VolatileField private var isClosed = false
    /**
     * 映射原解码结束标记，将其设为 volatile 以发布结束状态。
     */
    @field:VolatileField private var sourceEnded = false

    /**
     * 内联到原 close 的返回路径，将原包装流实例交给后端释放。
     */
    @AsmInject(method = "close()V", target = InjectionPoint.TAIL, inline = true, require = 1, allow = 1)
    fun closeStreams() = DesktopHooks.backend.closeAudioStreams(this)
}
