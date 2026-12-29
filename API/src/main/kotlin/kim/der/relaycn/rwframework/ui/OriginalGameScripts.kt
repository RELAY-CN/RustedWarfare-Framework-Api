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
    private val previousModes = ArrayDeque<String>()
    private val mods = OriginalModList(dom, ::content, ::request)
    private var settings = emptyList<GameSetting>()
    private var pendingSave: java.util.concurrent.atomic.AtomicReference<CommandResult>? = null
    private var serverRefresh: java.util.concurrent.atomic.AtomicBoolean? = null

    /**
     * 顺序执行以顶层分号分隔的表达式，跳过空白片段。
     *
     * 之前表达式已产生的副作用不会因后续失败而回滚；业务提交完成仍由异步回调报告。
     *
     * @param script 受信任原文档的事件脚本
     * @throws IllegalArgumentException 引号或括号不闭合，或表达式格式无效
     * @throws IllegalStateException 所需内容、DOM 或业务状态不可用
     */
    override fun execute(script: String) {
        val calls = split(script, ';').map { it.trim() }.filter { it.isNotEmpty() }
        // 原版保存按钮紧接着执行返回，只有提交成功后才允许退出当前文档。
        if (calls.size == 2 && calls.first() == "saveSettings()" &&
            calls.last() in setOf("back()", "backWarnIfOverlappingKeyBinding()") && settings.isNotEmpty()
        ) {
            if (pendingSave != null) return
            val result = java.util.concurrent.atomic.AtomicReference<CommandResult>()
            val command = settingsCommand()
            pendingSave = result
            try {
                client.submit(command, result::set)
            } catch (failure: Exception) {
                if (pendingSave === result) pendingSave = null
                throw failure
            }
            return
        }
        calls.forEach { evaluate(it) }
    }
    /**
     * 校验已加载文档使用小写 .rml 扩展名，此实现不在此处绑定 DOM。
     *
     * @param path 宿主报告的文档资源路径
     * @throws IllegalArgumentException 路径不以 .rml 结尾
     */
    override fun documentLoaded(path: String) {
        require(path.endsWith(".rml"))
        mods.reset()
        pendingSave = null
        settings = emptyList()
        serverRefresh = null
    }
    /**
     * 在 UI 线程应用异步提交后的最新内容。
     *
     * @param deltaSeconds 距离上一帧的秒数
     * @throws IllegalArgumentException 时间不是有限数或小于零
     */
    override fun update(deltaSeconds: Float) {
        require(deltaSeconds.isFinite() && deltaSeconds >= 0)
        pendingSave?.get()?.let { result ->
            pendingSave = null
            when (result) {
                CommandResult.Success -> invoke("back", emptyList())
                is CommandResult.Rejected -> rejected(result.message)
            }
            return
        }
        mods.update()
        if (serverRefresh?.get() == true) {
            serverRefresh = null
            showServers()
        }
    }

    /**
     * 求值字面量或函数调用，函数参数先递归求值。
     *
     * 除字面量与函数调用外只公开当前文档的 mode，不开放任意变量访问。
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
        if (text == "mode") return mode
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
        "hasReloadSupport", "hasWorkshopSupport" -> false
        "getValueById" -> dom.getAttribute(args.single() as String, "value").orEmpty()
        "mp.loadUsername" -> dom.setAttribute("username", "value", client.snapshot().playerName)
        "mp.getUsernameFromInterface" -> dom.getAttribute("username", "value").orEmpty().trim()
        "refreshServerList" -> {
            if (GameContentCapability.SERVER_DIRECTORY !in content().capabilities) {
                dom.setInnerRml("serverListData", "当前宿主未提供服务器目录")
                dom.setAttribute("refreshButton", "disabled", "disabled")
            } else if (serverRefresh == null) {
                val done = java.util.concurrent.atomic.AtomicBoolean()
                serverRefresh = done
                dom.setInnerRml("serverListData", "正在刷新…")
                request(GameContentRequest.RefreshServers) { done.set(true) }
            }
            null
        }
        "mods.loadMods" -> mods.load()
        "mods.setModFilter" -> mods.filter(args.single() as String)
        "mods.applyModFilter" -> mods.filter()
        "mods.disableAllAsk" -> mods.disableAll()
        "mods.saveMods" -> mods.save(reload = false)
        "mods.reloadModDataAsk" -> mods.save(reload = true)
        "open", "openAfterHelpPopup", "openIfNotDemo" -> navigate(name, args, args.getOrNull(1) as? String ?: mode)
        "back", "backOrClose", "backWarnIfOverlappingKeyBinding" -> {
            navigate(if (name == "backOrClose") name else "back", args, previousModes.lastOrNull() ?: "maps/skirmish", back = true)
        }
        "getMapThumbnail" -> thumbnail(args.single() as String)
        "getHTMLMapNameFromPath", "getMapNameFromPath" -> {
            val mapId = args.single() as String
            scenarios()?.find { it.mapId == mapId }?.title
                ?: client.snapshot().maps.find { it.id == mapId }?.title
                ?: mapId.substringAfterLast('/').removeSuffix(".tmx")
        }
        "showLevelOptions" -> {
            dom.setAttribute("aiDifficulty", "value", difficulty().toString())
            val sandbox = dom.getInnerRml("typeSelector") != null
            if (sandbox) {
                dom.setAttribute("typeSelector", "disabled", "disabled")
                val defaults = content().sandboxDefaults
                val count = defaults.aiCount.toString()
                if (defaults.aiCount > 7) addSandboxOption("numberOfAIs", count, count)
                // 原版的 5 固定表示混战。仅为超出原版表单范围的宿主默认值补充选项。
                val teams = when {
                    !defaults.teamedUp -> "5"
                    defaults.alliedAiCount == 4 -> addSandboxOption("aiTeams", "allies4", "4 ally vs all")
                    else -> (defaults.alliedAiCount + 1).toString()
                }
                dom.setAttribute("numberOfAIs", "value", count)
                dom.setAttribute("aiTeams", "value", teams)
            } else if (!isSkirmish(mode, scenarios()?.find { it.mapId == mode })) {
                for (id in listOf("numberOfAIs", "aiTeams")) {
                    if (dom.getInnerRml(id) != null) dom.setAttribute(id, "disabled", "disabled")
                }
            }
            if (dom.getInnerRml("advancedButton") != null) dom.setAttribute("advancedButton", "style", "display: none;")
            null
        }
        // 两个原生渲染器在初始化下拉框时都会触发 change，此时用户还没有请求选图。
        "showSandboxMapSelectOnChange" -> {
            if (dom.getAttribute("typeSelector", "disabled") == null && dom.getAttribute("typeSelector", "value") in listOf("1", "2")) {
                invoke("showSandboxMapSelect", emptyList())
            }
            null
        }
        "showSandboxMapSelect" -> {
            if (scenarios(sandbox = true).isNullOrEmpty()) rejected("当前宿主未提供沙盒地图")
            else invoke("open", listOf("levelSelect.rml", SANDBOX))
            null
        }
        "loadConfigAndStartSwitchToAdvanced", "loadConfigAndStartNewSandboxInAdvanced" -> {
            rejected("高级开局设置暂未接入")
            null
        }
        "loadConfigAndStartNewSandbox" -> { startMap(args.first() as String, sandbox = true); null }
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
        "startNew", "loadConfigAndStartNew" -> { startMap(args.first() as String); null }
        "loadSettings" -> { loadSettings(); null }
        "saveSettings" -> {
            if (settings.isNotEmpty() && pendingSave == null) submit(settingsCommand())
            null
        }
        "closeSettings" -> {
            pendingSave = null
            settings = emptyList()
            null
        }
        "updateRenderScaleInSettings" -> {
            listOf("uiRenderScale", "renderDensity").forEach { id ->
                if (dom.getInnerRml(id + "Display") != null) dom.setInnerRml(id + "Display", "x" + escape(dom.getAttribute(id, "value").orEmpty()))
            }; null
        }
        else -> platform(name, args)
    }

    private fun showServers() {
        val directory = content()
        val text = directory.errors[GameContentCapability.SERVER_DIRECTORY]
            ?: directory.servers.joinToString("\n") { it.title }.ifEmpty { "暂无服务器" }
        dom.setInnerRml("serverListData", escape(text))
    }

    private fun navigate(name: String, args: List<Any?>, next: String, back: Boolean = false): Any? {
        // 载入文档会同步求值占位符。只有平台成功切页，才允许历史栈前进或后退。
        val previous = mode
        mode = next
        var loaded = false
        try {
            val result = platform(name, args)
            loaded = true
            if (back) previousModes.removeLastOrNull() else previousModes.addLast(previous)
            return result
        } finally {
            if (!loaded) mode = previous
        }
    }

    private fun scenarios(sandbox: Boolean = false) = (client as? GameContent)?.content()
        ?.takeIf { GameContentCapability.SCENARIOS in it.capabilities }
        ?.scenarios?.filter { (it.kind == GameContentSnapshot.ScenarioKind.SANDBOX) == sandbox }

    private fun difficulty() = client.snapshot().settings.find { it.id == "aiDifficulty" }?.value?.toIntOrNull() ?: 0

    private fun isSkirmish(mapId: String, scenario: GameContentSnapshot.Scenario?) =
        if (scenario == null) mapId.startsWith("maps/skirmish/") else scenario.kind == GameContentSnapshot.ScenarioKind.SKIRMISH

    private fun startMap(mapId: String, sandbox: Boolean = false) {
        val available = scenarios(sandbox)
        if (sandbox && available.isNullOrEmpty()) {
            rejected("当前宿主未提供沙盒地图")
            return
        }
        val selected = if (available == null) {
            require(client.snapshot().maps.any { it.id == mapId }) { "Unknown original map: $mapId" }
            null
        } else {
            requireNotNull(available.singleOrNull { it.mapId == mapId }) { "Unknown original map: $mapId" }
        }
        selected?.unavailableReason?.let { rejected(it); return }
        val level = dom.getAttribute("aiDifficulty", "value")?.toInt() ?: difficulty()
        val options = try {
            if (sandbox || isSkirmish(mapId, selected)) readSkirmishOptions(sandbox) else null
        } catch (failure: IllegalArgumentException) {
            rejected(failure.message ?: "无效的 AI 配置")
            return
        }
        if (selected == null) submit(GameCommand.StartSinglePlayer(mapId, level, options))
        else request(GameContentRequest.StartScenario(selected.id, level, options))
    }

    private fun addSandboxOption(id: String, value: String, label: String): String {
        if (dom.getAttribute(id, "data-sandbox-option") != value) {
            val options = checkNotNull(dom.getInnerRml(id))
            dom.setInnerRml(id, """$options<option value="$value">$label</option>""")
            dom.setAttribute(id, "data-sandbox-option", value)
        }
        return value
    }

    private fun readSkirmishOptions(sandbox: Boolean): SkirmishOptions? {
        val count = dom.getAttribute("numberOfAIs", "value")
        val teams = dom.getAttribute("aiTeams", "value")
        if (count == null && teams == null) return null
        val total = requireNotNull(count?.toIntOrNull()) { "无效的 AI 数量" }
        val options = when (teams) {
            "5" -> SkirmishOptions(total, teamedUp = false)
            "allies4" -> {
                require(sandbox && dom.getAttribute("aiTeams", "data-sandbox-option") == teams) { "无效的 AI 队伍" }
                SkirmishOptions(total, 4)
            }
            else -> {
                val mode = requireNotNull(teams?.toIntOrNull()?.takeIf { it in 1..4 }) { "无效的 AI 队伍" }
                SkirmishOptions(total, mode - 1)
            }
        }
        options.validateFor(skirmishMap = true, sandbox = sandbox)
        return options
    }

    private fun thumbnail(id: String) = "thumbnail:assets:" + id.removeSuffix(".tmx") + "_map.png"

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
            SANDBOX -> {
                action = "sandboxOptions.rml"
                entries = scenarios(sandbox = true).orEmpty().map { it.mapId to it.title }
            }
            else -> {
                action = "levelOptions.rml"
                entries = scenarios()?.filter { it.mapId.startsWith("$mode/") }?.map { it.mapId to it.title }
                    ?: client.snapshot().maps.filter { it.id.startsWith("$mode/") }.map { it.id to it.title }
            }
        }
        val template = checkNotNull(dom.getInnerRml("mapTemplateHolder")) { "Missing original map template" }
        val savesOnly = mode == "saves" || mode == "replays"
        // 保留原文档的图片、编辑按钮和布局；仅替换原版 Root.showMaps 的四个模板字段。
        val markup = entries.mapIndexed { index, (id, title) ->
            val argument = "'" + id.replace("\\", "\\\\").replace("'", "\\'") + "'"
            val script = if (savesOnly) "$action($argument)" else "open('$action', $argument)"
            val edit = if (savesOnly) "${action}Edit($argument)" else ""
            val image = if (savesOnly) "" else {
                val eagerLimit = if (mode.startsWith("/SD/")) 2 else 18
                (if (index > eagerLimit) "lazy:" else "") + thumbnail(id)
            }
            val values = mapOf("_NAME_" to title, "_ONCLICK_" to script, "_ONCLICKEDIT_" to edit, "_IMG_" to image)
            // 单次替换避免名称中的模板标记被再次当作代码或图片字段展开。
            Regex("_NAME_|_ONCLICK_|_ONCLICKEDIT_|_IMG_").replace(template) { escape(values.getValue(it.value)) }
        }.joinToString("")
        val emptyMessage = when (mode) {
            "saves" -> "暂无存档"
            "replays" -> "暂无回放"
            else -> "当前目录没有可用地图"
        }
        dom.setInnerRml("mapHolder", markup.ifEmpty { "<p>$emptyMessage</p>" })
        val classes = dom.getAttribute("mapHolder", "class").orEmpty().split(Regex("\\s+"))
            .filter { it.isNotEmpty() && it != "savesOnly" && it != "notSavesOnly" }
        dom.setAttribute("mapHolder", "class", (classes + if (savesOnly) "savesOnly" else "notSavesOnly").joinToString(" "))
    }

    private fun settingsCommand() = GameCommand.ApplySettings(settings.associate { setting ->
        setting.id to if (setting.kind == SettingKind.BOOLEAN) (dom.getAttribute(setting.id, "checked") != null).toString()
        else checkNotNull(dom.getAttribute(setting.id, "value")) { "Missing setting value: ${setting.id}" }
    })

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

    private fun request(request: GameContentRequest, completed: (GameContentResult) -> Unit = {}) {
        val service = checkNotNull(client as? GameContent) { "Original content service is unavailable" }
        check(request.capability in service.content().capabilities) { "Unsupported original action: ${request.capability}" }
        service.request(request) { result ->
            if (result is GameContentResult.Rejected) rejected(result.reason)
            completed(result)
        }
    }

    /**
     * 原文档表达式的分词辅助入口。
     */
    companion object {
        private const val SANDBOX = "sandbox"
        internal fun escape(text: String) = text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&#39;")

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
