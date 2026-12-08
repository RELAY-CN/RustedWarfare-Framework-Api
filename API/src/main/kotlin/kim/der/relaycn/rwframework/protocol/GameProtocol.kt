package kim.der.relaycn.rwframework.protocol

import kim.der.relaycn.rwframework.ui.GameClient

/** 替换完整的房间业务与帧前后处理。模拟权由平台提供的引擎服务显式控制。 */
interface GameProtocol : GameClient, AutoCloseable {
    /**
     * 在宿主推进当前帧之前处理命令与网络输入。
     *
     * @param deltaSeconds 本帧步长，秒
     */
    fun beforeFrame(deltaSeconds: Float) {}
    /**
     * 在宿主完成当前帧之后发布或同步状态。
     *
     * @param deltaSeconds 本帧步长，秒
     */
    fun afterFrame(deltaSeconds: Float) {}
}
