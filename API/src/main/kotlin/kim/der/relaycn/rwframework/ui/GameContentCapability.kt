package kim.der.relaycn.rwframework.ui

/** 宿主实际实现的内容能力；读取和破坏性写入分开声明，避免只读目录误开启删除操作。 */
enum class GameContentCapability {
    SCENARIOS, SERVER_DIRECTORY, SAVES, SAVE_GAME, LOAD_SAVE, RENAME_SAVE, DELETE_SAVE,
    REPLAYS, PLAY_REPLAY, DELETE_REPLAY, MODS, CHANGE_MODS, KEY_BINDINGS, CHANGE_KEY_BINDINGS,
    ABOUT, PLUGIN_PAGES,
}
