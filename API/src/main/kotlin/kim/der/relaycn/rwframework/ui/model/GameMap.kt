package kim.der.relaycn.rwframework.ui

/**
 * 供界面选择的地图，不暴露引擎对象。
 *
 * @property id 宿主识别的地图标识，提交命令时原样传回，不能视为任意可读取路径
 * @property title 用户可见的地图名称
 */
data class GameMap(val id: String, val title: String)
