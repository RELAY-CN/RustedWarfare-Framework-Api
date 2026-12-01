package kim.der.relaycn.rwframework.ui

/** 成功表示业务动作完成；连接成功必须等待入房握手，不能以 TCP 连接完成代替。 */
sealed class CommandResult {
    object Success : CommandResult()
    data class Rejected(val message: String) : CommandResult()
}
