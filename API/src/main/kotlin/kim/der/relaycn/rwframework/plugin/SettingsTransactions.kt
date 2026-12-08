package kim.der.relaycn.rwframework.plugin

/**
 * 协调多个设置事务的提交、逆序回滚和最终资源释放。
 */
object SettingsTransactions {
    /**
     * 按输入顺序提交，失败时逆序回滚已尝试的事务，包括抛错的当前事务。
     *
     * 无论成功失败都逆序关闭全部事务。提交失败保留原异常，回滚与关闭异常以 suppressed 附加；
     * 仅清理失败时通过返回值报告，此时数据已经提交，不能称保存失败。
     *
     * @param transactions 已准备好的事务，顺序决定提交先后
     * @return 提交成功后的清理异常；提交和清理均成功时为 null
     * @throws Throwable 任一事务提交失败时重新抛出原异常
     */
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
