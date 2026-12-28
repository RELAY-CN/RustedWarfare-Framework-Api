package kim.der.relaycn.rwframework.protocol

import kim.der.relaycn.rwframework.ui.GameClient

/** 替换完整的房间业务与帧前后处理。模拟权由平台提供的引擎服务显式控制。 */
interface GameProtocol : GameClient, GameFrameListener, AutoCloseable {
    // 保留协议类型上的 JVM 默认方法，兼容已编译的协议插件。
    override fun beforeFrame(deltaSeconds: Float) = super.beforeFrame(deltaSeconds)

    override fun afterFrame(deltaSeconds: Float) = super.afterFrame(deltaSeconds)
}
