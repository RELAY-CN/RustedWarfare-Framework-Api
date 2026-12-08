package kim.der.relaycn.rwframework.desktop

import kim.der.relaycn.asm.api.annotation.AsmMixin
import kim.der.relaycn.asm.api.annotation.At
import kim.der.relaycn.asm.api.annotation.InjectionPoint
import kim.der.relaycn.asm.api.annotation.Redirect

/**
 * 接管原 UI 更新过程中的绘制，允许后端跳过不可见菜单。
 */
@AsmMixin("com/LibRocket")
object MenuRenderMixin {
    /**
     * 转发当前 UI 的绘制决策，不替代原 postUpdate 的其他逻辑。
     *
     * @param rocket 原 render 调用的 LibRocket 接收者
     */
    @JvmStatic
    @Redirect(method = "postUpdate()V", at = At(InjectionPoint.INVOKE, target = "com/LibRocket.render()V"),
        require = 1, allow = 1)
    fun renderVisibleUi(rocket: Any) = menu.renderVisibleUi(rocket)
}
