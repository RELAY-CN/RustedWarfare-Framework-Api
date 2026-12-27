package kim.der.relaycn.headless.model

/**
 * 原生房间的地图类型，枚举顺序对应游戏协议。
 *
 * @property fileType 包含前导点的文件扩展名，未知类型为 `UNKNOWN`。仅凭扩展名无法区分地图来源。
 */
enum class MapType(val fileType: String) {
    /** 游戏资源自带的 TMX 地图。 */
    DefaultMap(".tmx"),
    /** 自定义 TMX 地图，与 [DefaultMap] 使用相同扩展名。 */
    CustomMap(".tmx"),
    /** 从游戏存档恢复对局。 */
    SavedGames(".rwsave"),
    /** 未知地图类型，扩展名字段使用同名占位值。 */
    UNKNOWN("UNKNOWN"),
}
