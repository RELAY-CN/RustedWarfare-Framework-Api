package kim.der.relaycn.rwframework.ui

data class RoomSnapshot(
    val localIsHost: Boolean,
    val options: RoomOptions,
    val players: List<PlayerSnapshot>,
    val canStart: Boolean
)
