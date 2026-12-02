package kim.der.relaycn.rwframework.plugin

/** rollback 必须可在 commit 部分失败后调用；提交成功仍需 close 释放资源。 */
interface SettingsTransaction : AutoCloseable {
    fun commit()
    fun rollback()
    override fun close() {}
}
