package kim.der.relaycn.rwframework.ui

/**
 * 原版文档的脚本与生命周期入口，展示插件仅负责转发而不重复解释业务动作。
 *
 * 实现在 UI 线程使用；未知脚本必须报告失败，不能静默视为执行成功。
 */
interface OriginalUiScripts {
    /**
     * 执行受信任原版文档产生的脚本；不能用作外部输入的任意求值入口。
     * @param script 原版文档事件表达式
     */
    fun execute(script: String)

    /**
     * 文档完成加载后绑定内容和状态。
     * @param path 当前文档的资源相对路径
     */
    fun documentLoaded(path: String)

    /**
     * 推进文档脚本生命周期。
     * @param deltaSeconds 距离上一帧的秒数
     */
    fun update(deltaSeconds: Float)
}
