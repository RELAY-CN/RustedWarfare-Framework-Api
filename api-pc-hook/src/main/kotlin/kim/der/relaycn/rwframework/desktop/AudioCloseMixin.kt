package kim.der.relaycn.rwframework.desktop

import kim.der.relaycn.asm.api.annotation.AsmInject
import kim.der.relaycn.asm.api.annotation.AsmMixin
import kim.der.relaycn.asm.api.annotation.InjectionPoint

@AsmMixin("com/corrodinggames/rts/java/audio/lwjgl/ThreadedWrappingAudioInputStream")
class AudioCloseMixin {
    @AsmInject(method = "close()V", target = InjectionPoint.TAIL, inline = true, require = 1, allow = 1)
    fun closeStreams() = DesktopHooks.backend.closeAudioStreams(this)
}
