package kim.der.relaycn.rwframework.ui

interface GameListener {
    fun onSnapshot(snapshot: GameSnapshot)
    fun onEvent(event: GameEvent)
}
