package kim.der.relaycn.rwframework.ui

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
