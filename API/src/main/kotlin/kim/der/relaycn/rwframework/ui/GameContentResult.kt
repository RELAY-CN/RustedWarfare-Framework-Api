package kim.der.relaycn.rwframework.ui

/** 内容动作的实际执行结果；成功后读取服务最新快照。 */
sealed class GameContentResult {
    /** 操作已真实完成，而非仅加入执行队列。 */
    object Success : GameContentResult()
    /**
     * 操作未完成，原因应可直接展示给用户。
     *
     * @property reason 拒绝或执行失败的原因
     */
    data class Rejected(val reason: String) : GameContentResult()
}
