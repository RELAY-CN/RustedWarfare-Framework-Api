package kim.der.relaycn.headless.api

import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class HeadlessGameTest {
    @Test
    fun schedulingAloneCannotAcknowledgeNativeCommands() {
        val scheduler = object : AbstractGameFunction {
            override fun suspendMainThreadOperations(run: Runnable) = run.run()
            override val neverEnd = intArrayOf(0, 0)
        }
        assertThrows(UnsupportedOperationException::class.java) { scheduler.flushPendingCommandPackets() }
        assertThrows(UnsupportedOperationException::class.java) { scheduler.prepareStartGameSynchronization() }
        assertThrows(UnsupportedOperationException::class.java) { scheduler.createUnitAtTickZero(0, "builder", 1f, 2f) }
    }
}
