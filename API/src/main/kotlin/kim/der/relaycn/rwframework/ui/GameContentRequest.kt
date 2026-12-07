package kim.der.relaycn.rwframework.ui

/**
 * 目录与内容管理动作；对局操作由 [GameCommand] 表达。
 *
 * 宿主执行时必须重新校验能力、条目存在性、文件名、权限和游戏阶段，不能仅信任 UI 禁用状态。
 * @property capability 执行该请求所需能力
 */
sealed class GameContentRequest(val capability: GameContentCapability) {
    /** 刷新服务器目录。 */
    object RefreshServers : GameContentRequest(GameContentCapability.SERVER_DIRECTORY)
    /** 启动目录中的单人场景；难度沿用引擎整数级别。 */
    data class StartScenario(val scenarioId: String, val difficulty: Int = 0) : GameContentRequest(GameContentCapability.SCENARIOS)
    /** 创建存档；默认拒绝覆盖同名存档。 */
    data class SaveGame(val name: String, val overwrite: Boolean = false) : GameContentRequest(GameContentCapability.SAVE_GAME)
    /** 载入已有存档。 */
    data class LoadSave(val saveId: String) : GameContentRequest(GameContentCapability.LOAD_SAVE)
    /** 重命名存档，不能隐式覆盖另一存档。 */
    data class RenameSave(val saveId: String, val name: String) : GameContentRequest(GameContentCapability.RENAME_SAVE)
    /** 删除已确认的存档。 */
    data class DeleteSave(val saveId: String) : GameContentRequest(GameContentCapability.DELETE_SAVE)
    /** 播放已有回放。 */
    data class PlayReplay(val replayId: String) : GameContentRequest(GameContentCapability.PLAY_REPLAY)
    /** 删除已确认的回放。 */
    data class DeleteReplay(val replayId: String) : GameContentRequest(GameContentCapability.DELETE_REPLAY)
    /** 保存模组启用选项，加载结果由后续快照表达。 */
    data class SetModEnabled(val modId: String, val enabled: Boolean) : GameContentRequest(GameContentCapability.CHANGE_MODS)
    /** 按当前选项重新加载模组；宿主必须拒绝不允许重载的游戏阶段。 */
    object ReloadMods : GameContentRequest(GameContentCapability.CHANGE_MODS)
    /** 绑定或清空动作槽位；槽位必须在快照给出的列表范围内。 */
    data class BindKey(val bindingId: String, val slot: Int, val stroke: GameContentSnapshot.KeyStroke?) :
        GameContentRequest(GameContentCapability.CHANGE_KEY_BINDINGS)
    /** 恢复宿主默认按键配置。 */
    object ResetKeyBindings : GameContentRequest(GameContentCapability.CHANGE_KEY_BINDINGS)
    /** 调用指定插件页面已公布的动作，三个标识均须匹配当前声明。 */
    data class InvokePluginAction(val pluginId: String, val pageId: String, val actionId: String) :
        GameContentRequest(GameContentCapability.PLUGIN_PAGES)
}
