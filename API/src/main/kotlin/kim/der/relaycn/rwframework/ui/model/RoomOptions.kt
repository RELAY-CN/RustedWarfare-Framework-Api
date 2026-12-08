package kim.der.relaycn.rwframework.ui

/**
 * 房间开局选项，构造本对象不校验宿主支持范围。
 *
 * @property mapId 从宿主地图目录选择的标识，空字符串表示尚未选择
 * @property startingCredits 原版引擎的初始资金预设编号，不是直接的货币数额
 * @property incomeMultiplier 资源收入倍率，合法范围由宿主校验
 * @property fog 原版引擎的迷雾模式编号
 * @property startingUnits 原版引擎的初始单位预设编号
 * @property aiDifficulty 原版引擎的 AI 难度级别
 * @property noNukes 是否禁用核武器
 * @property sharedControl 是否允许共享控制
 */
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
