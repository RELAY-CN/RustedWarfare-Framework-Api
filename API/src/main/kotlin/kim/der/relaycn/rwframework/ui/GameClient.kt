package kim.der.relaycn.rwframework.ui

/** 游戏业务边界。实现负责把命令串行送入引擎线程；展示层不持有原版引擎对象。 */
interface GameClient {
    fun snapshot(): GameSnapshot
    fun subscribe(listener: GameListener): Subscription
    fun submit(command: GameCommand, completion: (CommandResult) -> Unit)
}
