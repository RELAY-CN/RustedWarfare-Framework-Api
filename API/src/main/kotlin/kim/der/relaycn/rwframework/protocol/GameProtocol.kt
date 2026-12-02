package kim.der.relaycn.rwframework.protocol

import kim.der.relaycn.rwframework.ui.GameClient

/** 替换完整的房间业务与帧前后处理。模拟权由平台提供的引擎服务显式控制。 */
interface GameProtocol : GameClient, AutoCloseable {
    fun beforeFrame(deltaSeconds: Float) {}
    fun afterFrame(deltaSeconds: Float) {}
}
