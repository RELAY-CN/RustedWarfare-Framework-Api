package kim.der.relaycn.rwframework.patch

import kim.der.relaycn.asm.AsmRegistry
import kim.der.relaycn.asm.transformer.AsmProcessor
import kim.der.relaycn.asm.utils.transformer.ClassFileSource
import kim.der.relaycn.rwframework.desktop.*

/** 按 Devil 和 Slick 的目标清单应用桌面补丁。 */
internal class DesktopGameTransform {
    private val processor = AsmProcessor()

    init {
        listOf("StartupMixin", "AudioCloseMixin", "BattleroomFontMixin", "UiFrameMixin", "TextureMixin", "FramePacingMixin")
            .forEach { name ->
                val internalName = "kim/der/relaycn/rwframework/desktop/$name"
                AsmRegistry.register(requireNotNull(mixinSource.read(internalName)) { "Missing Mixin: $internalName" }, mixinSource)
            }
    }

    fun apply(type: String, bytes: ByteArray, hierarchy: ClassLoader): ByteArray {
        val patched = processor.transform(type, bytes, ClassFileSource.fromLoader(hierarchy))
        if (type !in renderTargets) return patched
        val rendered = GameRenderCalls.transform(patched)
        check(rendered !== patched) { "No matching desktop GL call in $type" }
        return rendered
    }

    private companion object {
        // 入口资源身份保持稳定，重复创建转换器不会重复注册同一 Mixin。
        val mixinSource = ClassFileSource.fromLoader(DesktopGameTransform::class.java.classLoader)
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
