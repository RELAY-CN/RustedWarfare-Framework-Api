package kim.der.relaycn.rwframework.ui

/**
 * 页面导航与引擎阶段分离；进入页面不隐式发出暂停、离开房间或启动游戏命令。
 * @param initial 初始页面
 */
class GameNavigation(initial: GamePage = GamePage.MAIN_MENU) {
    /** 当前页面，只有显式导航或引擎阶段变化时更新。 */
    var page: GamePage = initial
        private set
    private val history = mutableListOf<GamePage>()
    private var phase: GamePhase? = null

    /**
     * 打开不同页面时压入当前页；重复打开当前页不增加历史记录。
     *
     * @param destination 要显示的页面，本方法不检查其业务能力或自动提交命令
     */
    fun open(destination: GamePage) {
        if (destination != page) {
            history.add(page)
            page = destination
        }
    }

    /**
     * 优先返回最近的历史页，没有历史记录时返回页面父级。
     *
     * @return 实际返回历史页或父页面时为 true；无可返回目标时保持当前页并返回 false
     */
    fun back(): Boolean {
        val target = if (history.isNotEmpty()) history.removeAt(history.lastIndex) else page.parent
        if (target == null) { return false }
        page = target
        return true
    }

    /**
     * 在房间、暂停和返回主菜单阶段切换页面；同阶段快照不打断用户浏览。
     * @param snapshot 最新业务状态
     */
    fun synchronize(snapshot: GameSnapshot) {
        if (phase == snapshot.phase) { return }
        val previous = phase
        phase = snapshot.phase
        val target = when (snapshot.phase) {
            GamePhase.ROOM -> GamePage.ROOM
            GamePhase.PAUSED -> GamePage.PAUSE
            GamePhase.MENU -> if (previous != null) GamePage.MAIN_MENU else null
            else -> null
        }
        if (target != null) {
            history.clear()
            page = target
        }
    }

    /**
     * 返回页面不可用原因；空目录不等于能力缺失。
     * @param target 待检查页面
     * @param snapshot 当前业务状态
     * @param content 可选服务快照
     * @return null 表示页面可用，否则为可展示原因
     */
    fun unavailableReason(target: GamePage, snapshot: GameSnapshot, content: GameContentSnapshot?): String? {
        if (target == GamePage.ROOM && snapshot.room == null) { return "尚未进入房间" }
        if (target == GamePage.PAUSE && !snapshot.canResume) { return "没有可继续的游戏" }
        val capability = when (target) {
            GamePage.CAMPAIGN, GamePage.SKIRMISH, GamePage.CHALLENGE, GamePage.SANDBOX -> GameContentCapability.SCENARIOS
            GamePage.SERVERS -> GameContentCapability.SERVER_DIRECTORY
            GamePage.SAVES -> GameContentCapability.SAVES
            GamePage.REPLAYS -> GameContentCapability.REPLAYS
            GamePage.MODS -> GameContentCapability.MODS
            GamePage.KEY_BINDINGS -> GameContentCapability.KEY_BINDINGS
            GamePage.ABOUT -> GameContentCapability.ABOUT
            GamePage.PLUGINS -> GameContentCapability.PLUGIN_PAGES
            else -> null
        }
        return if (capability != null && content?.capabilities?.contains(capability) != true) {
            "当前宿主尚未提供${target.title}"
        } else { null }
    }
}
