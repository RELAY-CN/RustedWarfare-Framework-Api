package kim.der.relaycn.rwframework.ui

/**
 * 原版单人地图的 AI 配置。实际可放置人数还受地图出生点限制。
 *
 * @property aiCount AI 总数，范围 0 至 9，仅沙盒允许 0
 * @property alliedAiCount 与玩家同队的 AI 数，最多 4 个且不超过总数
 * @property teamedUp 分队时其余 AI 共同对抗玩家，混战时各自为战且没有盟友
 * @throws IllegalArgumentException 人数越界或混战指定了盟友
 */
data class SkirmishOptions(val aiCount: Int = 4, val alliedAiCount: Int = 0, val teamedUp: Boolean = true) {
    init {
        require(aiCount in 0..9) { "AI 数量应为 0 至 9" }
        require(alliedAiCount in 0..4 && alliedAiCount <= aiCount) { "盟友最多 4 个且不能超过 AI 总数" }
        require(teamedUp || alliedAiCount == 0) { "混战模式不能指定盟友" }
    }

    /**
     * 宿主解析真实地图后、修改引擎状态前校验开局类型。
     *
     * @param skirmishMap 是否使用遭遇战地图
     * @param sandbox 是否从沙盒入口进入
     * @throws IllegalArgumentException 地图不允许配置 AI 或普通遭遇战缺少 AI
     */
    fun validateFor(skirmishMap: Boolean, sandbox: Boolean) {
        require(skirmishMap || sandbox) { "此地图不支持自定义 AI" }
        require(sandbox || aiCount > 0) { "遭遇战至少需要 1 个 AI" }
    }
}
