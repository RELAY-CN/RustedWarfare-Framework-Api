package kim.der.relaycn.rwframework.ui

/** 宿主实际实现的内容能力；读取和破坏性写入分开声明，避免只读目录误开启删除操作。 */
enum class GameContentCapability {
    /** 列出并启动单人场景。 */
    SCENARIOS,
    /** 读取并刷新服务器目录。 */
    SERVER_DIRECTORY,
    /** 浏览存档目录，不隐含读写或删除权限。 */
    SAVES,
    /** 把当前游戏保存为存档。 */
    SAVE_GAME,
    /** 载入存档。 */
    LOAD_SAVE,
    /** 重命名存档。 */
    RENAME_SAVE,
    /** 删除存档。 */
    DELETE_SAVE,
    /** 浏览回放目录。 */
    REPLAYS,
    /** 播放兼容的回放。 */
    PLAY_REPLAY,
    /** 删除回放。 */
    DELETE_REPLAY,
    /** 浏览模组和加载状态。 */
    MODS,
    /** 修改模组选项及请求重载。 */
    CHANGE_MODS,
    /** 读取按键动作和槽位。 */
    KEY_BINDINGS,
    /** 修改或恢复默认按键绑定。 */
    CHANGE_KEY_BINDINGS,
    /** 读取关于页与外部链接。 */
    ABOUT,
    /** 浏览插件页面并调用其显式动作。 */
    PLUGIN_PAGES,
}
