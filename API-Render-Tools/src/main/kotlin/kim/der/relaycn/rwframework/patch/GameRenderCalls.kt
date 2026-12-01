package kim.der.relaycn.rwframework.patch

import kim.der.relaycn.asm.api.annotation.RedirectStaticOwner
import kim.der.relaycn.asm.transformer.StaticCallRedirects
import kim.der.relaycn.rwframework.GameGL

/** GameGL 的静态方法签名决定桌面 GL 和 Android GLES 共用的调用范围。 */
@RedirectStaticOwner(
    "org/lwjgl/opengl/GL11", "org/lwjgl/opengl/GL13", "org/lwjgl/opengl/GL14",
    "org/lwjgl/opengl/GL15", "org/lwjgl/opengl/GL20", "org/lwjgl/opengl/GL30",
    "android/opengl/GLES20", bridge = GameGL::class,
)
object GameRenderCalls {
    private val rules = StaticCallRedirects(GameRenderCalls::class.java)

    fun transform(bytes: ByteArray): ByteArray = rules.transform(bytes)
}
