package kim.der.relaycn.rwframework.ui

/**
 * 原文档渲染器共用的业务解释器，仅处理受信任文档产生的有限表达式。
 *
 * 在 UI 线程串行使用；平台操作和未内建的调用交给宿主，宿主须对未知调用明确报错。
 *
 * @param client 业务命令、状态及可选内容服务入口
 * @param dom 当前文档的 DOM 访问边界
 * @param platform 平台函数分发器，接收函数名与求值后的参数并返回结果
 * @param rejected 业务命令或内容动作异步拒绝时的提示回调，线程由业务实现决定
 */
class OriginalGameScripts(
    private val client: GameClient,
    private val dom: OriginalUiScriptHost,
    private val platform: (String, List<Any?>) -> Any?,
    private val rejected: (String) -> Unit,
) : OriginalUiScripts {
    private var mode = "maps/skirmish"
    private var settings = emptyList<GameSetting>()

    /**
     * 顺序执行以顶层分号分隔的表达式，跳过空白片段。
     *
     * 之前表达式已产生的副作用不会因后续失败而回滚；业务提交完成仍由异步回调报告。
     *
     * @param script 受信任原文档的事件脚本
     * @throws IllegalArgumentException 引号或括号不闭合，或表达式格式无效
     * @throws IllegalStateException 所需内容、DOM 或业务状态不可用
     */
    override fun execute(script: String) { split(script, ';').filter { it.isNotBlank() }.forEach { evaluate(it) } }
    /**
     * 校验已加载文档使用小写 .rml 扩展名，此实现不在此处绑定 DOM。
     *
     * @param path 宿主报告的文档资源路径
     * @throws IllegalArgumentException 路径不以 .rml 结尾
     */
    override fun documentLoaded(path: String) { require(path.endsWith(".rml")) }
    /**
     * 校验帧时间，此实现没有需要逐帧推进的脚本状态。
     *
     * @param deltaSeconds 距离上一帧的秒数
     * @throws IllegalArgumentException 时间不是有限数或小于零
     */
    override fun update(deltaSeconds: Float) { require(deltaSeconds.isFinite() && deltaSeconds >= 0) }

    /**
     * 求值字面量或函数调用，函数参数先递归求值。
     *
     * 只支持 null、布尔值、可转为 Double 的数字、引号字符串及函数调用；
     * 不提供通用算术、变量访问或任意代码执行环境。宿主函数自身仍可能产生副作用。
     *
     * @param source 受信任原文档中的单个表达式
     * @return 字面量或函数结果；无返回值的业务动作通常返回 null
     * @throws IllegalArgumentException 表达式、函数名、参数数量或内容标识无效
     * @throws IllegalStateException 所需业务能力、DOM 或当前状态不可用
     * @throws ClassCastException 函数参数类型不符合当前分支要求
     * @throws IndexOutOfBoundsException 按索引读取的必需参数缺失
     * @throws NoSuchElementException 需要单个或首个参数的函数收到空列表
     */
    fun evaluate(source: String): Any? {
        val text = source.trim()
        if (text == "null") return null
        if (text == "true" || text == "false") return text.toBoolean()
        text.toDoubleOrNull()?.let { return it }
        if (text.length >= 2 && text.first() in "\"'" && text.last() == text.first())
            return text.substring(1, text.length - 1).replace("\\'", "'").replace("\\\"", "\"").replace("\\\\", "\\")
        val opening = text.indexOf('(')
        require(opening > 0 && text.endsWith(')')) { "Unsupported original expression: $source" }
        val name = text.substring(0, opening).trim()
        require(Regex("[A-Za-z_][A-Za-z0-9_.]*").matches(name)) { "Invalid original function: $source" }
        val raw = text.substring(opening + 1, text.length - 1)
        val args = if (raw.isBlank()) emptyList() else split(raw, ',').map(::evaluate)
        return invoke(name, args)
    }

    private fun invoke(name: String, args: List<Any?>): Any? = when (name) {
        "hideUnless" -> if (args.single() == true) "" else "hide"
        "hideIf" -> if (args.single() == true) "hide" else ""
        "hideIfMobile" -> if (platform("isMobile", emptyList()) == true) "hide" else ""
        "ifCondition" -> if (args[0] == true) args[1] else args[2]
        "canResume" -> client.snapshot().canResume
        "usingMods" -> (client as? GameContent)?.content()?.capabilities?.contains(GameContentCapability.MODS) == true
        "hasReloadSupport" -> false
        "open", "openAfterHelpPopup", "openIfNotDemo" -> {
            (args.getOrNull(1) as? String)?.let { mode = it }
            platform(name, args)
        }
        "showMaps" -> { showMaps(); null }
        "loadGame" -> {
            val id = args.single() as String
            require(content().saves.any { it.id == id }) { "Unknown original save: $id" }
            request(GameContentRequest.LoadSave(id)); null
        }
        "loadReplay" -> {
            val id = args.single() as String
            val replay = content().replays.singleOrNull { it.id == id }
                ?: error("Unknown original replay: $id")
            check(replay.unavailableReason == null) { replay.unavailableReason.orEmpty() }
            request(GameContentRequest.PlayReplay(id)); null
        }
        "startNew" -> {
            val id = args.first() as String
            require(client.snapshot().maps.any { it.id == id }) { "Unknown original map: $id" }
            submit(GameCommand.StartSinglePlayer(id)); null
        }
        "loadSettings" -> { loadSettings(); null }
        "saveSettings" -> {
            submit(GameCommand.ApplySettings(settings.associate { setting ->
                setting.id to if (setting.kind == SettingKind.BOOLEAN) (dom.getAttribute(setting.id, "checked") != null).toString()
                else checkNotNull(dom.getAttribute(setting.id, "value")) { "Missing setting value: ${setting.id}" }
            })); null
        }
        "closeSettings" -> { settings = emptyList(); null }
        "updateRenderScaleInSettings" -> {
            listOf("uiRenderScale", "renderDensity").forEach { id ->
                if (dom.getInnerRml(id + "Display") != null) dom.setInnerRml(id + "Display", "x" + escape(dom.getAttribute(id, "value").orEmpty()))
            }; null
        }
        else -> platform(name, args)
    }

    private fun showMaps() {
        val action: String
        val entries: List<Pair<String, String>>
        when (mode) {
            "saves" -> {
                val snapshot = content()
                check(GameContentCapability.LOAD_SAVE in snapshot.capabilities) { "Loading saves is unavailable" }
                action = "loadGame"
                entries = snapshot.saves.map { it.id to it.title }
            }
            "replays" -> {
                val snapshot = content()
                check(GameContentCapability.PLAY_REPLAY in snapshot.capabilities) { "Playing replays is unavailable" }
                action = "loadReplay"
                entries = snapshot.replays.map { it.id to (it.title + (it.unavailableReason?.let { reason -> " ($reason)" } ?: "")) }
            }
            else -> {
                action = "startNew"
                entries = client.snapshot().maps.filter { it.id.startsWith("$mode/") }.map { it.id to it.title }
            }
        }
        val template = checkNotNull(dom.getInnerRml("mapTemplateHolder")) { "Missing original map template" }
        val savesOnly = mode == "saves" || mode == "replays"
        // 保留原文档的图片、编辑按钮和布局；仅替换原版 Root.showMaps 的四个模板字段。
        val markup = entries.mapIndexed { index, (id, title) ->
            val argument = "'" + id.replace("\\", "\\\\").replace("'", "\\'") + "'"
            val script = if (savesOnly) "$action($argument)" else "open('levelOptions.rml', $argument)"
            val edit = if (savesOnly) "${action}Edit($argument)" else ""
            val image = if (savesOnly) "" else {
                val eagerLimit = if (mode.startsWith("/SD/")) 2 else 18
                (if (index > eagerLimit) "lazy:" else "") + "thumbnail:assets:" +
                    id.replace(".tmx", "") + "_map.png"
            }
            val values = mapOf("_NAME_" to title, "_ONCLICK_" to script, "_ONCLICKEDIT_" to edit, "_IMG_" to image)
            // 单次替换避免名称中的模板标记被再次当作代码或图片字段展开。
            Regex("_NAME_|_ONCLICK_|_ONCLICKEDIT_|_IMG_").replace(template) { escape(values.getValue(it.value)) }
        }.joinToString("")
        dom.setInnerRml("mapHolder", markup)
        val classes = dom.getAttribute("mapHolder", "class").orEmpty().split(Regex("\\s+"))
            .filter { it.isNotEmpty() && it != "savesOnly" && it != "notSavesOnly" }
        dom.setAttribute("mapHolder", "class", (classes + if (savesOnly) "savesOnly" else "notSavesOnly").joinToString(" "))
    }

    private fun loadSettings() {
        settings = client.snapshot().settings.filter { dom.getInnerRml(it.id) != null }
        // 原文档是字段事实源，宿主未公布的字段必须禁用，不能让用户误以为已保存。
        val markup = checkNotNull(dom.getInnerRml("body")) { "Missing original settings body" }
            .replace(Regex("<!--[\\s\\S]*?-->"), "")
        Regex("<(?:input|select)\\b[^>]*>", RegexOption.IGNORE_CASE).findAll(markup).forEach { match ->
            val tag = match.value
            if (Regex("\\bdata-settings(?:\\s|=|/|>)").containsMatchIn(tag)) {
                val id = Regex("\\bid=[\"']([^\"']+)[\"']").find(tag)?.groupValues?.get(1)
                    ?: error("Original setting has no ID")
                if (settings.none { it.id == id }) {
                    dom.setAttribute(id, "disabled", "disabled")
                    dom.setAttribute(id, "title", "当前宿主不支持此设置")
                }
            }
        }
        settings.forEach { setting ->
            dom.setAttribute(setting.id, if (setting.kind == SettingKind.BOOLEAN) "checked" else "value", setting.value)
        }
    }

    private fun submit(command: GameCommand) = client.submit(command) { result ->
        if (result is CommandResult.Rejected) rejected(result.message)
    }

    private fun content() = checkNotNull(client as? GameContent) { "Original content service is unavailable" }.content()

    private fun request(request: GameContentRequest) {
        val service = checkNotNull(client as? GameContent) { "Original content service is unavailable" }
        check(request.capability in service.content().capabilities) { "Unsupported original action: ${request.capability}" }
        service.request(request) { result ->
            if (result is GameContentResult.Rejected) rejected(result.reason)
        }
    }

    /**
     * 原文档表达式的分词辅助入口。
     */
    companion object {
        private fun escape(text: String) = text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&#39;")

        /**
         * 按顶层分隔符切分，保留引号或括号内的分隔符。
         *
         * 返回片段保留原空白、引号和转义，末尾分隔符产生空片段；空输入返回单个空字符串。
         * 括号和引号本身有更高解析优先级，常用分隔符为逗号或分号。
         *
         * @param source 待切分的表达式或表达式列表
         * @param separator 只在引号之外且括号深度为零时生效的分隔符
         * @return 按原顺序排列的原文片段
         * @throws IllegalArgumentException 括号不平衡、引号未闭合或引号内转义未结束
         */
        fun split(source: String, separator: Char): List<String> {
            val result = mutableListOf<String>()
            var quote: Char? = null
            var depth = 0
            var start = 0
            var escaped = false
            source.forEachIndexed { index, char ->
                if (escaped) { escaped = false; return@forEachIndexed }
                if (char == '\\' && quote != null) { escaped = true; return@forEachIndexed }
                if (quote != null) { if (char == quote) quote = null; return@forEachIndexed }
                when (char) {
                    '\'', '"' -> quote = char
                    '(' -> depth++
                    ')' -> { depth--; require(depth >= 0) { "Unbalanced script: $source" } }
                    separator -> if (depth == 0) { result += source.substring(start, index); start = index + 1 }
                }
            }
            require(quote == null && depth == 0 && !escaped) { "Unterminated script: $source" }
            result += source.substring(start)
            return result
        }
    }
}
