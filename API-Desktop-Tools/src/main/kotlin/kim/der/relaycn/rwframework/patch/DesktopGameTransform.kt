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

    /**
     * 先应用已注册桌面 Mixin，再对指定渲染类重定向 GL 调用。
     *
     * @param type JVM 内部类名
     * @param bytes 原版 classfile 字节
     * @param hierarchy 调用方提供的层级加载器，不转移所有权
     * @return Mixin 与可选绘图转换后的字节
     * @throws IllegalStateException 指定的渲染目标没有匹配到可重定向调用
     */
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
