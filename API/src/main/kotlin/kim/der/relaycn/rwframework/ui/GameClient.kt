package kim.der.relaycn.rwframework.ui

/** 游戏业务边界。实现负责把命令串行送入引擎线程；展示层不持有原版引擎对象。 */
interface GameClient {
    fun snapshot(): GameSnapshot
    fun subscribe(listener: GameListener): Subscription
    fun submit(command: GameCommand, completion: (CommandResult) -> Unit)
}

fun interface Subscription : AutoCloseable {
    override fun close()
}

interface GameListener {
    fun onSnapshot(snapshot: GameSnapshot)
    fun onEvent(event: GameEvent)
}

enum class GamePhase { MENU, CONNECTING, ROOM, PLAYING, PAUSED, CLOSED }

data class GameSnapshot(
    val phase: GamePhase = GamePhase.MENU,
    val playerName: String = "Player",
    val room: RoomSnapshot? = null,
    val maps: List<GameMap> = emptyList(),
    val settings: List<GameSetting> = emptyList(),
    val canResume: Boolean = false
)

data class GameMap(val id: String, val title: String)
data class PlayerSnapshot(val id: Int, val name: String, val team: Int, val local: Boolean, val spectator: Boolean)
data class RoomOptions(
    val mapId: String = "",
    val startingCredits: Int = 0,
    val incomeMultiplier: Float = 1f,
    val fog: Int = 2,
    val startingUnits: Int = 1,
    val aiDifficulty: Int = 0,
    val noNukes: Boolean = false,
    val sharedControl: Boolean = false
)
data class RoomSnapshot(
    val localIsHost: Boolean,
    val options: RoomOptions,
    val players: List<PlayerSnapshot>,
    val canStart: Boolean
)
enum class SettingKind { BOOLEAN, TEXT, NUMBER, CHOICE }
data class GameSetting(
    val id: String,
    val title: String,
    val value: String,
    val kind: SettingKind,
    val choices: List<String> = emptyList()
)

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

/** 成功表示业务动作完成；连接成功必须等待入房握手，不能以 TCP 连接完成代替。 */
sealed class CommandResult {
    object Success : CommandResult()
    data class Rejected(val message: String) : CommandResult()
}

sealed class GameEvent {
    data class Chat(val playerId: Int, val playerName: String, val message: String, val teamOnly: Boolean = false) : GameEvent()
    data class Notice(val title: String, val message: String) : GameEvent()
    data class Error(val message: String) : GameEvent()
    data class Loading(val message: String, val progress: Float? = null) : GameEvent()
}
