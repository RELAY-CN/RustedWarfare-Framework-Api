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
 * @property sandboxDefaults 沙盒未指定 AI 配置时的宿主默认值，供选图页初始化控件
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
    val sandboxDefaults: SkirmishOptions = SkirmishOptions(),
) {
    /** 单人内容分类，对应原版战役、遭遇战、挑战和沙盒入口。 */
    enum class ScenarioKind {
        /** 依照战役关卡组织的内容。 */
        CAMPAIGN,
        /** 使用遭遇战规则的地图。 */
        SKIRMISH,
        /** 预设目标或特殊条件的挑战场景。 */
        CHALLENGE,
        /** 自由试验或编辑用途的沙盒场景。 */
        SANDBOX
    }

    /**
     * 场景条目；[unavailableReason] 非空时仅可浏览。
     *
     * @property id 传给 StartScenario 的稳定场景标识
     * @property title 用户可见标题
     * @property kind 场景入口分类
     * @property mapId 对应 [GameMap.id] 的地图标识
     * @property description 场景简介，空字符串表示无附加说明
     * @property unavailableReason 无法启动的原因；null 表示未声明限制
     */
    data class Scenario(
        val id: String,
        val title: String,
        val kind: ScenarioKind,
        val mapId: String,
        val description: String = "",
        val unavailableReason: String? = null,
    )

    /**
     * 联网目录条目；加入操作沿用 [GameCommand.JoinServer]。
     *
     * @property id 目录内稳定标识
     * @property title 房间或服务器显示名
     * @property address 提交给 JoinServer 的连接地址
     * @property mapTitle 当前地图的显示名，未知时为空字符串
     * @property players 当前玩家数量
     * @property maxPlayers 公布的玩家容量
     * @property passwordRequired 是否需要用户提供入房密码
     * @property version 服务器公布的版本文本
     * @property unavailableReason 无法加入的原因；null 表示目录未声明限制
     */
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

    /**
     * 存档标识为宿主分配的稳定 ID；时间使用 Unix 毫秒，未知时为空。
     *
     * @property id 宿主分配的存档标识，不可当作未校验文件路径
     * @property title 存档显示名
     * @property modifiedAt 最后修改时间的 Unix 毫秒值；null 表示未知
     */
    data class SavedGame(val id: String, val title: String, val modifiedAt: Long? = null)

    /**
     * 回放可能因版本或模组不兼容而只可管理、不能播放。
     *
     * @property id 宿主分配的回放标识
     * @property title 回放显示名
     * @property modifiedAt 最后修改时间的 Unix 毫秒值；null 表示未知
     * @property unavailableReason 无法播放的原因；null 表示未声明限制
     */
    data class Replay(
        val id: String,
        val title: String,
        val modifiedAt: Long? = null,
        val unavailableReason: String? = null,
    )

    /**
     * 模组的启用配置、实际加载状态和错误分别表达，避免保存选项后假报已加载。
     *
     * @property id 宿主分配的模组标识
     * @property title 模组显示名
     * @property enabled 已保存的启用选项
     * @property loaded 模组当前是否实际加载
     * @property description 模组简介
     * @property error 加载错误说明；null 表示没有已报告错误
     * @property requiresReload 配置变更是否仍需重载才能生效
     */
    data class Mod(
        val id: String,
        val title: String,
        val enabled: Boolean,
        val loaded: Boolean,
        val description: String = "",
        val error: String? = null,
        val requiresReload: Boolean = false,
    )

    /**
     * 一项按键动作；[slots] 中的空值表示该槽位未绑定。
     *
     * @property id 按键动作的稳定标识
     * @property title 动作显示名
     * @property slots 按从零开始的槽位索引排列的绑定，null 表示未绑定
     */
    data class KeyBinding(val id: String, val title: String, val slots: List<KeyStroke?>)

    /**
     * 平台无关的按键名及修饰键；[key] 采用宿主公布的稳定名称，如 `ENTER`、`A`。
     *
     * @property key 宿主公布的稳定按键名
     * @property control 是否要求 Ctrl 修饰键
     * @property alt 是否要求 Alt 修饰键
     * @property shift 是否要求 Shift 修饰键
     */
    data class KeyStroke(val key: String, val control: Boolean = false, val alt: Boolean = false, val shift: Boolean = false)

    /**
     * 关于页内容；链接交由平台宿主确认和打开，不作为游戏命令执行。
     *
     * @property title 产品或页面标题
     * @property version 显示用版本文本
     * @property text 版权、说明等正文
     * @property links 链接显示名到 URL 的映射，打开前由宿主校验
     */
    data class About(val title: String, val version: String, val text: String, val links: Map<String, String> = emptyMap())

    /**
     * 插件页面仅允许调用其已声明动作，不能承载引擎脚本。
     *
     * @property pluginId 提供页面的插件 ID
     * @property id 插件内的页面标识
     * @property title 页面标题
     * @property text 页面正文
     * @property actions 本页面允许调用的显式动作
     */
    data class PluginPage(val pluginId: String, val id: String, val title: String, val text: String, val actions: List<PluginAction>)

    /**
     * 插件显式声明的动作与不可用原因。
     *
     * @property id 页面内的动作标识
     * @property title 动作显示名
     * @property unavailableReason 无法执行的原因；null 表示未声明限制
     */
    data class PluginAction(val id: String, val title: String, val unavailableReason: String? = null)
}
