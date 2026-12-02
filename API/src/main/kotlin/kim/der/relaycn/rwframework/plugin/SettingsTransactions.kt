package kim.der.relaycn.rwframework.plugin

object SettingsTransactions {
    /** 提交失败抛异常并回滚；提交成功后的清理异常单独返回，调用方必须报告但不能称保存失败。 */
    fun commit(transactions: List<SettingsTransaction>): Throwable? {
        val attempted = mutableListOf<SettingsTransaction>()
        var failure: Throwable? = null
        var cleanupFailure: Throwable? = null
        try {
            transactions.forEach { attempted.add(it); it.commit() }
        } catch (error: Throwable) {
            failure = error
            attempted.asReversed().forEach {
                try { it.rollback() } catch (rollback: Throwable) { error.addSuppressed(rollback) }
            }
        } finally {
            transactions.asReversed().forEach {
                try { it.close() } catch (error: Throwable) {
                    val previous = failure ?: cleanupFailure
                    if (previous == null) cleanupFailure = error else previous.addSuppressed(error)
                }
            }
        }
        failure?.let { throw it }
        return cleanupFailure
    }
}
