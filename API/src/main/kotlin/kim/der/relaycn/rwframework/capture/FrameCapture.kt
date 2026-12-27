package kim.der.relaycn.rwframework.capture

import java.util.concurrent.Future

/** 宿主提供的可选帧采样能力，通过 `PluginServices` 按本接口类型查找。 */
fun interface FrameCapture {
    /**
     * 请求读取下一幅完成合成的宿主画面，包括引擎与界面。请求可从任意线程发起。
     *
     * @return 可由工作线程等待的结果，禁止在渲染线程调用阻塞的 `get`。读取失败时 `get` 抛出
     * [java.util.concurrent.ExecutionException]。暂停或关闭宿主时，尚未完成的请求会取消。
     * @throws IllegalStateException 已有待完成请求，或宿主已暂停或关闭
     */
    fun request(): Future<CapturedFrame>
}
