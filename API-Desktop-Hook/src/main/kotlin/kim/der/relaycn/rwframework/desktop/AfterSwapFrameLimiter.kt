package kim.der.relaycn.rwframework.desktop

/**
 * 可选的交换缓冲后限帧能力；实现后由桌面补丁替代原 Display.sync 调用。
 */
interface AfterSwapFrameLimiter {
    /**
     * 接收原限帧调用的目标帧率，由后端协调交换缓冲与等待时机。
     *
     * 回调运行在原 updateAndRender 调用线程；框架本身不睡眠或切换线程。
     *
     * @param fps 原宿主提供的每秒目标帧数，特殊值的处理由后端决定
     */
    fun limitAfterSwap(fps: Int)
}
