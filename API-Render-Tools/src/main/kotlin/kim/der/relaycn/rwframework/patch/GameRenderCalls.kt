package kim.der.relaycn.rwframework.patch

import kim.der.relaycn.asm.api.annotation.RedirectStaticOwner
import kim.der.relaycn.asm.transformer.StaticCallRedirects
import kim.der.relaycn.asm.utils.transformer.ClassFileSource
import kim.der.relaycn.rwframework.GameGL

/** GameGL 的静态方法签名决定桌面 GL 和 Android GLES 共用的调用范围。 */
@RedirectStaticOwner(
    "org/lwjgl/opengl/GL11", "org/lwjgl/opengl/GL13", "org/lwjgl/opengl/GL14",
    "org/lwjgl/opengl/GL15", "org/lwjgl/opengl/GL20", "org/lwjgl/opengl/GL30",
    "android/opengl/GLES20", bridge = GameGL::class,
)
object GameRenderCalls {
    // 离线工具在此确定唯一资源来源，不加载 bridge 或其方法签名中的业务类型。
    private val rules = ClassFileSource.fromLoader(GameRenderCalls::class.java.classLoader).let { source ->
        val name = "kim/der/relaycn/rwframework/patch/GameRenderCalls"
        StaticCallRedirects(requireNotNull(source.read(name)) { "Missing rule classfile: $name" }, source)
    }

    /**
     * 按 GameGL 签名重定向静态绘图调用，规则读取不会初始化运行时后端。
     *
     * @param bytes classfile、独立 DEX 或包含 class 条目的 ZIP/JAR 字节
     * @return 转换结果；没有匹配调用时返回原数组
     * @throws IllegalArgumentException 输入格式不支持，或需要改写带签名的 JAR
     * @see kim.der.relaycn.asm.transformer.StaticCallRedirects.transform
     */
    fun transform(bytes: ByteArray): ByteArray = rules.transform(bytes)
}
