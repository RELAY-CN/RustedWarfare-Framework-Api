package kim.der.relaycn.rwframework.ui

/**
 * 原版文档脚本访问展示层的最小 DOM 边界，供 libRocket 与 RmlUi 共用。
 *
 * 方法均在 UI 线程调用，元素查找范围为当前文档。不存在的元素读取为空，写入必须明确报错。
 * 本接口不执行游戏动作；游戏业务仍通过 [GameClient] 与 [GameContent] 进入宿主。
 */
interface OriginalUiScriptHost {
    /**
     * 打开原版资源文档，不接受任意外部路径。
     * @param path 宿主资源根目录内的文档相对路径
     */
    fun openDocument(path: String)

    /**
     * 读取元素属性。
     * @param elementId 当前文档中的元素 ID
     * @param name 属性名
     * @return 属性值；元素或属性不存在时为空
     */
    fun getAttribute(elementId: String, name: String): String?

    /**
     * 写入元素属性。
     * @param elementId 当前文档中的元素 ID
     * @param name 属性名
     * @param value 属性值
     */
    fun setAttribute(elementId: String, name: String, value: String)

    /**
     * 读取元素的内部标记。
     * @param elementId 当前文档中的元素 ID
     * @return 内部标记；元素不存在时为空
     */
    fun getInnerRml(elementId: String): String?

    /**
     * 替换元素的内部标记，调用方负责转义纯文本。
     * @param elementId 当前文档中的元素 ID
     * @param rml 受信任的内部标记
     */
    fun setInnerRml(elementId: String, rml: String)
}
