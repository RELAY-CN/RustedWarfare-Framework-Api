package kim.der.relaycn.rwframework.ui

sealed class GameEvent {
    data class Chat(val playerId: Int, val playerName: String, val message: String, val teamOnly: Boolean = false) : GameEvent()
    data class Notice(val title: String, val message: String) : GameEvent()
    data class Error(val message: String) : GameEvent()
    data class Loading(val message: String, val progress: Float? = null) : GameEvent()
}
