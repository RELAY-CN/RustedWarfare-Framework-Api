package kim.der.relaycn.rwframework.ui

/** 所有展示实现共享的原版页面标识和父级，插件子页由内容快照提供。 */
enum class GamePage(val title: String, val parent: GamePage?) {
    MAIN_MENU("主菜单", null),
    SINGLE_PLAYER("单人游戏", MAIN_MENU),
    CAMPAIGN("战役", SINGLE_PLAYER),
    SKIRMISH("遭遇战", SINGLE_PLAYER),
    CHALLENGE("挑战", SINGLE_PLAYER),
    SANDBOX("沙盒", SINGLE_PLAYER),
    MULTIPLAYER("多人游戏", MAIN_MENU),
    SERVERS("服务器列表", MULTIPLAYER),
    ROOM("房间", MULTIPLAYER),
    MAPS("地图", SINGLE_PLAYER),
    SAVES("存档", MAIN_MENU),
    REPLAYS("回放", MAIN_MENU),
    MODS("模组", MAIN_MENU),
    SETTINGS("设置", MAIN_MENU),
    GRAPHICS("图像", SETTINGS),
    AUDIO("声音", SETTINGS),
    GAMEPLAY("游戏", SETTINGS),
    CONTROLS("操作", SETTINGS),
    KEY_BINDINGS("按键绑定", CONTROLS),
    ADVANCED("高级", SETTINGS),
    PAUSE("暂停", null),
    ABOUT("关于", MAIN_MENU),
    PLUGINS("插件", MAIN_MENU),
}
