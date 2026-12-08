package kim.der.relaycn.rwframework.ui

/** 成功表示业务动作完成；连接成功必须等待入房握手，不能以 TCP 连接完成代替。 */
sealed class CommandResult {
    /**
     * 业务动作已完成，不能用于表示只加入执行队列或仅建立传输连接。
     */
    object Success : CommandResult()
    /**
     * 业务操作未成功完成。
     *
     * @property message 适合向用户展示的拒绝或失败原因
     */
    data class Rejected(val message: String) : CommandResult()
}
