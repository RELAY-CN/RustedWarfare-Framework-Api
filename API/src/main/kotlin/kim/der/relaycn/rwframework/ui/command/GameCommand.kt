package kim.der.relaycn.rwframework.ui

sealed class GameCommand {
    data class HostRoom(val playerName: String, val password: String? = null, val publicRoom: Boolean = false, val useMods: Boolean = true) : GameCommand()
    data class JoinServer(val address: String, val playerName: String, val password: String? = null) : GameCommand()
    object CancelJoin : GameCommand()
    data class ConfigureRoom(val options: RoomOptions) : GameCommand()
    data class SetPlayerTeam(val playerId: Int, val team: Int, val spectator: Boolean = false) : GameCommand()
    data class KickPlayer(val playerId: Int) : GameCommand()
    object StartGame : GameCommand()
    data class StartSinglePlayer(val mapId: String, val difficulty: Int = 0) : GameCommand()
    object PauseGame : GameCommand()
    object ResumeGame : GameCommand()
    data class LeaveGame(val reason: String = "User left") : GameCommand()
    object ReturnToRoom : GameCommand()
    data class SendChat(val text: String, val teamOnly: Boolean = false) : GameCommand()
    data class ApplySettings(val values: Map<String, String>) : GameCommand()
}
