package kim.der.relaycn.rwframework.ui

/**
 * 监听注册的释放句柄，持有者结束使用时负责关闭。
 */
fun interface Subscription : AutoCloseable {
    /**
     * 撤销对应监听注册；已排队回调的处理由发布方约定，界面仍应防止关闭后的迟到更新。
     */
    override fun close()
}
