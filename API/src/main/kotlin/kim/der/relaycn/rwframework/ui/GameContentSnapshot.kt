package kim.der.relaycn.rwframework.ui

/**
 * 页面内容快照。空列表表示目录中没有条目，能力缺失表示宿主没有实现该功能。
 *
 * @property capabilities 真实可用能力
 * @property loading 正在刷新或扫描的目录能力
 * @property errors 各目录最近一次加载失败原因，刷新成功后移除
 * @property scenarios 单人场景，地图标识与 [GameMap.id] 保持一致
 * @property servers 服务器目录，不含密码
 * @property saves 存档目录
 * @property replays 回放目录
 * @property mods 模组及其装载状态
 * @property keyBindings 动作的当前按键绑定
 * @property about 版本、版权及外部链接
 * @property pluginPages 插件提供的页面和显式动作
 */
data class GameContentSnapshot(
    val capabilities: Set<GameContentCapability> = emptySet(),
    val loading: Set<GameContentCapability> = emptySet(),
    val errors: Map<GameContentCapability, String> = emptyMap(),
    val scenarios: List<Scenario> = emptyList(),
    val servers: List<Server> = emptyList(),
    val saves: List<SavedGame> = emptyList(),
    val replays: List<Replay> = emptyList(),
    val mods: List<Mod> = emptyList(),
    val keyBindings: List<KeyBinding> = emptyList(),
    val about: About? = null,
    val pluginPages: List<PluginPage> = emptyList(),
) {
    /** 单人内容分类，对应原版战役、遭遇战、挑战和沙盒入口。 */
    enum class ScenarioKind { CAMPAIGN, SKIRMISH, CHALLENGE, SANDBOX }

    /** 场景条目；[unavailableReason] 非空时仅可浏览。 */
    data class Scenario(
        val id: String,
        val title: String,
        val kind: ScenarioKind,
        val mapId: String,
        val description: String = "",
        val unavailableReason: String? = null,
    )

    /** 联网目录条目；加入操作沿用 [GameCommand.JoinServer]。 */
    data class Server(
        val id: String,
        val title: String,
        val address: String,
        val mapTitle: String = "",
        val players: Int = 0,
        val maxPlayers: Int = 0,
        val passwordRequired: Boolean = false,
        val version: String = "",
        val unavailableReason: String? = null,
    )

    /** 存档标识为宿主分配的稳定 ID；时间使用 Unix 毫秒，未知时为空。 */
    data class SavedGame(val id: String, val title: String, val modifiedAt: Long? = null)

    /** 回放可能因版本或模组不兼容而只可管理、不能播放。 */
    data class Replay(
        val id: String,
        val title: String,
        val modifiedAt: Long? = null,
        val unavailableReason: String? = null,
    )

    /** 模组的启用配置、实际加载状态和错误分别表达，避免保存选项后假报已加载。 */
    data class Mod(
        val id: String,
        val title: String,
        val enabled: Boolean,
        val loaded: Boolean,
        val description: String = "",
        val error: String? = null,
        val requiresReload: Boolean = false,
    )

    /** 一项按键动作；[slots] 中的空值表示该槽位未绑定。 */
    data class KeyBinding(val id: String, val title: String, val slots: List<KeyStroke?>)

    /** 平台无关的按键名及修饰键；[key] 采用宿主公布的稳定名称，如 `ENTER`、`A`。 */
    data class KeyStroke(val key: String, val control: Boolean = false, val alt: Boolean = false, val shift: Boolean = false)

    /** 关于页内容；链接交由平台宿主确认和打开，不作为游戏命令执行。 */
    data class About(val title: String, val version: String, val text: String, val links: Map<String, String> = emptyMap())

    /** 插件页面仅允许调用其已声明动作，不能承载引擎脚本。 */
    data class PluginPage(val pluginId: String, val id: String, val title: String, val text: String, val actions: List<PluginAction>)

    /** 插件显式声明的动作与不可用原因。 */
    data class PluginAction(val id: String, val title: String, val unavailableReason: String? = null)
}
