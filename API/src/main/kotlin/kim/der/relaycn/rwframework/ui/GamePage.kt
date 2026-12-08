package kim.der.relaycn.rwframework.ui

/**
 * 所有展示实现共享的原版页面标识和父级，插件子页由内容快照提供。
 *
 * @property title 默认中文页面标题
 * @property parent 无历史记录时返回的父页面；null 表示根页面
 */
enum class GamePage(val title: String, val parent: GamePage?) {
    /** 游戏主入口，没有可回退的父页面。 */
    MAIN_MENU("主菜单", null),
    /** 汇总单人场景分类与地图入口。 */
    SINGLE_PLAYER("单人游戏", MAIN_MENU),
    /** 浏览战役关卡，需要宿主提供场景能力。 */
    CAMPAIGN("战役", SINGLE_PLAYER),
    /** 浏览遭遇战场景。 */
    SKIRMISH("遭遇战", SINGLE_PLAYER),
    /** 浏览挑战场景。 */
    CHALLENGE("挑战", SINGLE_PLAYER),
    /** 浏览沙盒场景。 */
    SANDBOX("沙盒", SINGLE_PLAYER),
    /** 汇总建房与加入服务器入口。 */
    MULTIPLAYER("多人游戏", MAIN_MENU),
    /** 浏览及刷新服务器目录。 */
    SERVERS("服务器列表", MULTIPLAYER),
    /** 展示当前房间、玩家及开局操作。 */
    ROOM("房间", MULTIPLAYER),
    /** 从业务快照公布的地图中选择条目。 */
    MAPS("地图", SINGLE_PLAYER),
    /** 浏览存档，具体操作取决于宿主分别公布的能力。 */
    SAVES("存档", MAIN_MENU),
    /** 浏览回放和可用的播放、管理操作。 */
    REPLAYS("回放", MAIN_MENU),
    /** 展示模组选项、加载状态与错误。 */
    MODS("模组", MAIN_MENU),
    /** 汇总设置分类，保存通过业务命令完成。 */
    SETTINGS("设置", MAIN_MENU),
    /** 图像与渲染相关设置。 */
    GRAPHICS("图像", SETTINGS),
    /** 音量及声音相关设置。 */
    AUDIO("声音", SETTINGS),
    /** 游戏行为相关设置。 */
    GAMEPLAY("游戏", SETTINGS),
    /** 输入操作相关设置及按键绑定入口。 */
    CONTROLS("操作", SETTINGS),
    /** 展示按键动作及其绑定槽位。 */
    KEY_BINDINGS("按键绑定", CONTROLS),
    /** 宿主提供的高级设置。 */
    ADVANCED("高级", SETTINGS),
    /** 可继续游戏的暂停界面，进入该页本身不提交暂停命令。 */
    PAUSE("暂停", null),
    /** 显示版本、版权及经宿主处理的外部链接。 */
    ABOUT("关于", MAIN_MENU),
    /** 展示插件公布的页面与显式动作。 */
    PLUGINS("插件", MAIN_MENU),
}
