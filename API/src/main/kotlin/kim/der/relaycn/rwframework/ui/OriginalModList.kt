package kim.der.relaycn.rwframework.ui

import java.util.concurrent.ConcurrentLinkedQueue

/** 原文档的模组编辑状态。DOM 使用页面内索引，真实标识只在提交时交给宿主。 */
internal class OriginalModList(
    private val dom: OriginalUiScriptHost,
    private val content: () -> GameContentSnapshot,
    private val request: (GameContentRequest, (GameContentResult) -> Unit) -> Unit,
) {
    private val choices = mutableMapOf<String, Boolean>()
    private var visible = emptyMap<String, String>()
    private var query = ""
    private var pending = 0
    private var reloadAfterSave = false
    private var completions = ConcurrentLinkedQueue<GameContentResult>()

    fun reset() {
        choices.clear()
        visible = emptyMap()
        query = ""
        pending = 0
        reloadAfterSave = false
        // 旧页面还在途的提交只能写回旧队列，不能修改下一页 DOM。
        completions = ConcurrentLinkedQueue()
    }

    fun load() {
        if (pending != 0) return
        choices.clear()
        query = dom.getAttribute("modFilter", "value").orEmpty()
        render()
    }

    private fun remember() {
        visible.forEach { (key, id) -> choices[id] = dom.getAttribute(key, "checked") != null }
    }

    fun filter(value: String = query) {
        remember()
        query = value
        render()
    }

    fun disableAll() {
        if (pending != 0 || GameContentCapability.CHANGE_MODS !in content().capabilities) return
        content().mods.forEach { choices[it.id] = false }
        render()
    }

    fun save(reload: Boolean) {
        if (pending != 0 || GameContentCapability.CHANGE_MODS !in content().capabilities) return
        remember()
        val changes = content().mods.filter { choices.getOrDefault(it.id, it.enabled) != it.enabled }
        pending = changes.size
        reloadAfterSave = reload
        val queue = completions
        changes.forEach { mod ->
            request(GameContentRequest.SetModEnabled(mod.id, choices.getValue(mod.id))) { queue.add(it) }
        }
        if (pending == 0 && reload) reload() else if (pending > 0) render()
    }

    private fun reload() {
        pending = 1
        reloadAfterSave = false
        val queue = completions
        request(GameContentRequest.ReloadMods) { queue.add(it) }
        render()
    }

    fun update() {
        while (pending > 0) {
            val result = completions.poll() ?: return
            if (result is GameContentResult.Rejected) reloadAfterSave = false
            if (--pending == 0) {
                if (reloadAfterSave) reload() else load()
            }
        }
    }

    private fun render() {
        val snapshot = content()
        val template = checkNotNull(dom.getInnerRml("modTemplate")) { "Missing original mod template" }
        val onlyEnabled = dom.getAttribute("onlyEnabledMods", "checked") != null
        val shown = mutableMapOf<String, String>()
        val markup = buildString {
            snapshot.mods.forEachIndexed { index, mod ->
                val enabled = choices.getOrPut(mod.id) { mod.enabled }
                if (onlyEnabled && !enabled) return@forEachIndexed
                if (!mod.title.contains(query, true) && !mod.description.contains(query, true)) return@forEachIndexed
                val key = "mod-$index"
                shown[key] = mod.id
                val fields = mapOf(
                    "_ID_" to key, "_SESSIONID_" to index.toString(), "_NAME_" to mod.title,
                    "_DESCRIPTION_" to mod.description, "_ERROR_" to mod.error.orEmpty(),
                    "_CLASS_" to if (mod.error != null) "modItemError" else "",
                    "_MESSAGE_" to if (mod.requiresReload) "需要重新加载" else "",
                )
                append(field.replace(template) { OriginalGameScripts.escape(fields.getValue(it.value)) })
            }
        }
        dom.setInnerRml("modList", markup)
        visible = shown
        visible.forEach { (key, id) ->
            dom.setAttribute(key, "checked", choices.getValue(id).toString())
            if (pending > 0 || GameContentCapability.CHANGE_MODS !in snapshot.capabilities)
                dom.setAttribute(key, "disabled", "disabled")
        }
        val status = snapshot.errors[GameContentCapability.MODS] ?: when {
            GameContentCapability.MODS !in snapshot.capabilities -> "当前宿主不支持模组"
            GameContentCapability.CHANGE_MODS !in snapshot.capabilities -> "当前宿主仅支持查看模组"
            pending > 0 -> "正在应用模组设置…"
            snapshot.mods.isEmpty() -> "未找到模组"
            shown.size < snapshot.mods.size -> "显示 ${shown.size} / ${snapshot.mods.size}"
            else -> ""
        }
        dom.setInnerRml("filterStatus", OriginalGameScripts.escape(status))
    }

    private val field = Regex("_ID_|_SESSIONID_|_CLASS_|_NAME_|_DESCRIPTION_|_ERROR_|_MESSAGE_")
}
