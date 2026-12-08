package kim.der.relaycn.rwframework.ui

/**
 * 业务客户端发出的瞬时消息，持久展示状态由 [GameSnapshot] 承载。
 */
sealed class GameEvent {
    /**
     * 收到的聊天消息。
     *
     * @property playerId 消息来源的玩家标识，特殊系统消息的约定由宿主定义
     * @property playerName 发送者显示名
     * @property message 消息正文，展示层应按文本处理
     * @property teamOnly 是否为队伍频道消息
     */
    data class Chat(val playerId: Int, val playerName: String, val message: String, val teamOnly: Boolean = false) : GameEvent()
    /**
     * 供界面展示的一般通知，也用于报告保存成功后的资源清理异常。
     *
     * @property title 通知标题
     * @property message 通知正文
     */
    data class Notice(val title: String, val message: String) : GameEvent()
    /**
     * 宿主报告的业务错误。
     *
     * @property message 适合向用户展示的错误信息
     */
    data class Error(val message: String) : GameEvent()
    /**
     * 加载状态提示，进度未知时显示不定进度。
     *
     * @property message 当前加载步骤说明
     * @property progress 约定为 0 至 1 的完成比例；null 表示未知，本类型不自动校验范围
     */
    data class Loading(val message: String, val progress: Float? = null) : GameEvent()
}
