package kim.der.relaycn.rwframework.protocol

/** 宿主在帧线程同步调用的游戏更新监听器。回调应尽快返回，以免阻塞下一帧。 */
interface GameFrameListener {
    /**
     * 在宿主推进当前帧之前处理命令与输入。
     *
     * @param deltaSeconds 宿主传入的本帧步长，秒
     */
    fun beforeFrame(deltaSeconds: Float) {}

    /**
     * 在宿主完成当前帧的游戏更新后发布或同步状态。
     *
     * @param deltaSeconds 与帧前回调相同的步长，秒
     */
    fun afterFrame(deltaSeconds: Float) {}
}
