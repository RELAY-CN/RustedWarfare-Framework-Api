package kim.der.relaycn.rwframework.desktop

import kim.der.relaycn.asm.api.annotation.AsmInject
import kim.der.relaycn.asm.api.annotation.AsmMixin
import kim.der.relaycn.asm.api.annotation.InjectionPoint
import kim.der.relaycn.asm.api.annotation.Overwrite
import kim.der.relaycn.asm.api.annotation.Shadow

/**
 * 把 Slick 纹理创建、句柄替换及释放接入后端资源跟踪。
 */
@AsmMixin("org/newdawn/slick/opengl/TextureImpl")
class TextureMixin {
    /**
     * 原 TextureImpl 的缓存键；释放时优先使用，可能为 null。
     */
    @field:Shadow
    @JvmField
    var cacheName: String? = null

    /**
     * 原 TextureImpl 的资源引用，在没有 cacheName 时用于失效缓存。
     */
    @field:Shadow
    @JvmField
    var ref: String? = null

    /**
     * 原 TextureImpl 的 GL 纹理句柄；后端释放回调成功后清零。
     */
    @field:Shadow
    @JvmField
    var textureID: Int = 0

    /**
     * 在纹理构造完成后登记当前句柄，供后端管理原生资源。
     */
    // 实例方法内联后，this 指向 Slick 正在创建的纹理。
    @AsmInject(
        method = "<init>(Ljava/lang/String;II)V",
        target = InjectionPoint.TAIL,
        inline = true,
        require = 1,
        allow = 1,
    )
    fun created() = DesktopHooks.backend.trackTexture(this)

    /**
     * 在纹理句柄更新后重新登记，旧句柄的回收由后端处理。
     */
    @AsmInject(method = "setTextureID(I)V", target = InjectionPoint.TAIL, inline = true, require = 1, allow = 1)
    fun replaced() = DesktopHooks.backend.trackTexture(this)

    /**
     * 在原版纹理重载完成后登记当前句柄。
     */
    @AsmInject(method = "reload()V", target = InjectionPoint.TAIL, inline = true, require = 1, allow = 1)
    fun reloaded() = DesktopHooks.backend.trackTexture(this)

    /**
     * 以平台后端替代原释放实现，正常返回后将原纹理句柄清零。
     */
    @Overwrite(method = "release()V")
    fun release() {
        DesktopHooks.backend.releaseTexture(this, cacheName ?: ref)
        textureID = 0
    }
}
