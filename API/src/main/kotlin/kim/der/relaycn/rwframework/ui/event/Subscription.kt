package kim.der.relaycn.rwframework.ui

fun interface Subscription : AutoCloseable {
    override fun close()
}
