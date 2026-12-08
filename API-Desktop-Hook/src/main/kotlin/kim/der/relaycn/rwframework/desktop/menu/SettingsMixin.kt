package kim.der.relaycn.rwframework.desktop

import kim.der.relaycn.asm.api.annotation.AsmMixin
import kim.der.relaycn.asm.api.annotation.At
import kim.der.relaycn.asm.api.annotation.InjectionPoint
import kim.der.relaycn.asm.api.annotation.Redirect

/**
 * 把原设置脚本的文档切换和 checked 属性恢复交给菜单后端。
 */
@AsmMixin("com/corrodinggames/librocket/scripts/Root")
object SettingsMixin {
    /**
     * 转发原脚本中的文档打开调用。
     *
     * @param rocket 原 setDocument 的接收者
     * @param path 原文档路径，可为 null
     * @param metadata 原文档附带数据，可为 null
     * @return 后端返回的 ElementDocument 兼容对象或 null
     */
    @JvmStatic
    @Redirect(method = "open(Ljava/lang/String;Ljava/lang/Object;)V",
        at = At(InjectionPoint.INVOKE, target = DesktopTargets.CommonLibRocket +
            ".setDocument(Ljava/lang/String;Ljava/util/HashMap;)Lcom/ElementDocument;"),
        require = 1, allow = 1)
    fun openDocument(rocket: Any, path: String?, metadata: HashMap<*, *>?): Any? =
        menu.openDocument(rocket, path, metadata)

    /**
     * 转发加载设置时匹配到的 checked 属性写入。
     *
     * @param element 原 setAttribute 的接收者
     * @param attribute 匹配的属性名 checked
     * @param value 原脚本给出的属性值，可为 null
     */
    @JvmStatic
    @Redirect(method = "loadSettings()V",
        at = At(InjectionPoint.INVOKE, target = "com/Element.setAttribute(Ljava/lang/String;Ljava/lang/String;)V", args = ["ldc=checked"]),
        require = 2, allow = 2)
    fun setChecked(element: Any, attribute: String, value: String?) = menu.setChecked(element, attribute, value)
}
