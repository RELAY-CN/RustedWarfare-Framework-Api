package kim.der.relaycn.rwframework.plugin

/** rollback 必须可在 commit 部分失败后调用；提交成功仍需 close 释放资源。 */
interface SettingsTransaction : AutoCloseable {
    /**
     * 提交预备状态；部分失败后仍必须允许 rollback 恢复。
     */
    fun commit()
    /**
     * 撤销已尝试的提交，包括 commit 抛出异常前发生的部分更新。
     */
    fun rollback()
    /**
     * 释放预备资源，提交成功和失败后都应调用；默认实现无资源可释放。
     */
    override fun close() {}
}
