package kim.der.relaycn.rwframework.patch

import kim.der.relaycn.asm.AsmRegistry
import kim.der.relaycn.asm.transformer.AsmProcessor
import kim.der.relaycn.asm.utils.transformer.ClassFileSource
import kim.der.relaycn.rwframework.desktop.*

/** 按 Devil 和 Slick 的目标清单应用桌面补丁。 */
internal class DesktopGameTransform {
    private val processor = AsmProcessor()

    init {
        // Class literal 允许加载声明类，注册内部仍读 classfile，不初始化这些 Kotlin object。
        listOf(StartupMixin::class.java, AudioCloseMixin::class.java, BattleroomFontMixin::class.java,
            UiFrameMixin::class.java, TextureMixin::class.java, FramePacingMixin::class.java)
            .forEach(AsmRegistry::register)
    }

    fun apply(type: String, bytes: ByteArray, hierarchy: ClassLoader): ByteArray {
        val patched = processor.transform(type, bytes, ClassFileSource.fromLoader(hierarchy))
        if (type !in renderTargets) return patched
        val rendered = GameRenderCalls.transform(patched)
        check(rendered !== patched) { "No matching desktop GL call in $type" }
        return rendered
    }

    private companion object {
        val renderTargets = setOf(
            DesktopTargets.SlickRenderer,
            "org/newdawn/slick/AppletGameContainer\$Container",
            "org/newdawn/slick/opengl/pbuffer/FBOGraphics",
            "org/newdawn/slick/opengl/pbuffer/PBufferGraphics",
            "org/newdawn/slick/opengl/pbuffer/PBufferUniqueGraphics",
            "org/newdawn/slick/opengl/renderer/ImmediateModeOGLRenderer",
            "org/newdawn/slick/opengl/renderer/VAOGLRenderer",
            "org/newdawn/slick/opengl/renderer/VBORenderer",
            "org/newdawn/slick/tests/DistanceFieldTest",
            "org/newdawn/slick/tests/SlickCallableTest",
            "org/newdawn/slick/tests/TestUtils",
        )
    }
}
