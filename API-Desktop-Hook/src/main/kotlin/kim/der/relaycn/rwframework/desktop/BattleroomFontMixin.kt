package kim.der.relaycn.rwframework.desktop

import kim.der.relaycn.asm.api.annotation.AsmInject
import kim.der.relaycn.asm.api.annotation.AsmMixin
import kim.der.relaycn.asm.api.annotation.InjectionPoint

/**
 * 在原版文档加载结束后补充房间聊天字体准备。
 */
@AsmMixin(DesktopTargets.CommonLibRocket)
class BattleroomFontMixin {
    /**
     * 内联后使用当前 CommonLibRocket 实例准备聊天字体，由后端判断文档类型。
     */
    @AsmInject(
        method = "newDocumentLoaded(Lcom/ElementDocument;)V",
        target = InjectionPoint.TAIL,
        inline = true,
        require = 1,
        allow = 1,
    )
    fun prepareChatFont() = DesktopHooks.backend.prepareChatFont(this)
}
