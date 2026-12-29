package kim.der.relaycn.rwframework.ui

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.w3c.dom.Element
import org.xml.sax.InputSource
import java.io.StringReader
import javax.xml.parsers.DocumentBuilderFactory

/** 通过生成的事件验证原模板替换与脚本参数不会互相污染。 */
class OriginalGameScriptsTest {
    @Test
    fun validatesOptionsBeforeStartingTheEngine() {
        assertThrows(IllegalArgumentException::class.java) { SkirmishOptions(3, 1, teamedUp = false) }
        assertThrows(IllegalArgumentException::class.java) { SkirmishOptions(10) }
        assertThrows(IllegalArgumentException::class.java) { SkirmishOptions(9, 5) }
        assertThrows(IllegalArgumentException::class.java) { SkirmishOptions(-1) }
        assertThrows(IllegalArgumentException::class.java) { SkirmishOptions().validateFor(false, false) }
        assertThrows(IllegalArgumentException::class.java) { SkirmishOptions(0).validateFor(true, false) }
        SkirmishOptions(0).validateFor(false, true)
        SkirmishOptions(9, 4).validateFor(true, false)
    }

    @Test
    fun readsTeamOptionsOnlyForSkirmishAndSandbox() {
        val map = "custom/test.tmx"
        val campaign = "maps/normal/first.tmx"
        with(DocumentFixture(GameContentSnapshot(
            capabilities = setOf(GameContentCapability.SCENARIOS),
            scenarios = listOf(
                GameContentSnapshot.Scenario("play", "test", GameContentSnapshot.ScenarioKind.SKIRMISH, map),
                GameContentSnapshot.Scenario("edit", "test", GameContentSnapshot.ScenarioKind.SANDBOX, map),
                GameContentSnapshot.Scenario("first", "first", GameContentSnapshot.ScenarioKind.CAMPAIGN, campaign),
            ),
        ))) {
            markup["numberOfAIs"] = ""
            markup["aiTeams"] = ""
            scripts.execute("open('levelOptions.rml', '$map'); showLevelOptions()")
            assertNull(getAttribute("numberOfAIs", "disabled"))
            assertNull(getAttribute("aiTeams", "disabled"))
            setAttribute("aiDifficulty", "value", "-1")
            setAttribute("numberOfAIs", "value", "9")
            setAttribute("aiTeams", "value", "4")
            scripts.execute("loadConfigAndStartNew(mode)")
            assertEquals(GameContentRequest.StartScenario("play", -1, SkirmishOptions(9, 3)), requests.single())
            setAttribute("aiTeams", "value", "5")
            scripts.execute("loadConfigAndStartNew(mode)")
            assertEquals(GameContentRequest.StartScenario("play", -1, SkirmishOptions(9, 0, false)), requests.last())
            setAttribute("numberOfAIs", "value", "0")
            scripts.execute("loadConfigAndStartNewSandbox(mode)")
            assertEquals(GameContentRequest.StartScenario("edit", -1, SkirmishOptions(0, 0, false)), requests.last())
            scripts.execute("loadConfigAndStartNew('$campaign')")
            assertEquals(GameContentRequest.StartScenario("first", -1), requests.last())
            for ((count, teams) in listOf(0 to 1, 10 to 1, 1 to 4, 4 to 6, 4 to 0)) {
                setAttribute("numberOfAIs", "value", count.toString())
                setAttribute("aiTeams", "value", teams.toString())
                scripts.execute("loadConfigAndStartNew(mode)")
            }
            assertEquals(4, requests.size)
            assertEquals(5, rejections.size)
        }
    }

    @Test
    fun passesDifficultyAndTeamsToMapOnlyClient() {
        with(DocumentFixture(GameContentSnapshot())) {
            setAttribute("aiDifficulty", "value", "3")
            setAttribute("numberOfAIs", "value", "2")
            setAttribute("aiTeams", "value", "2")
            scripts.execute("startNew('maps/skirmish/test.tmx')")
            assertEquals(GameCommand.StartSinglePlayer("maps/skirmish/test.tmx", 3, SkirmishOptions(2, 1)), commands.single())
        }
    }

    @Test
    fun skipsUnavailableDirectoryAndIgnoresResultsAfterNavigation() {
        val fixture = DocumentFixture(GameContentSnapshot())
        with(fixture) {
            scripts.execute("mp.loadUsername(); refreshServerList()")
            assertEquals("Player", getAttribute("username", "value"))
            assertEquals("disabled", getAttribute("refreshButton", "disabled"))
            assertTrue(requests.isEmpty())
        }
        with(DocumentFixture(GameContentSnapshot(capabilities = setOf(GameContentCapability.SERVER_DIRECTORY)))) {
            scripts.execute("refreshServerList(); refreshServerList()")
            assertEquals(listOf(GameContentRequest.RefreshServers), requests)
            scripts.documentLoaded("mainMenu.rml")
            markup.clear()
            scripts.update(0f)
            assertTrue(markup.isEmpty())
        }
    }

    @Test
    fun preservesExtendedSandboxDefaults() {
        val map = "maps/skirmish/test.tmx"
        val defaults = SkirmishOptions(9, 4)
        with(DocumentFixture(GameContentSnapshot(
            capabilities = setOf(GameContentCapability.SCENARIOS),
            scenarios = listOf(GameContentSnapshot.Scenario("edit", "test", GameContentSnapshot.ScenarioKind.SANDBOX, map)),
            sandboxDefaults = defaults,
        ))) {
            markup["typeSelector"] = ""
            markup["numberOfAIs"] = """<option value="7">7</option>"""
            markup["aiTeams"] = """<option value="5">Free for all</option>"""
            scripts.execute("open('sandboxOptions.rml', '$map'); showLevelOptions(); showSandboxMapSelectOnChange()")
            assertEquals(map, scripts.evaluate("mode"))
            scripts.execute("loadConfigAndStartNewSandbox(mode)")
            assertEquals(GameContentRequest.StartScenario("edit", 2, defaults), requests.single())
            assertTrue("Free for all" in markup.getValue("aiTeams"))
            setAttribute("aiTeams", "value", "5")
            scripts.execute("loadConfigAndStartNewSandbox(mode)")
            assertEquals(GameContentRequest.StartScenario("edit", 2, SkirmishOptions(9, 0, false)), requests.last())
        }
    }

    @Test
    fun distinguishesSandboxAndSkirmishForTheSameMap() {
        val map = "maps/skirmish/test.tmx"
        val fixture = DocumentFixture(GameContentSnapshot(
            capabilities = setOf(GameContentCapability.SCENARIOS),
            scenarios = listOf(
                GameContentSnapshot.Scenario("play", "test", GameContentSnapshot.ScenarioKind.SKIRMISH, map),
                GameContentSnapshot.Scenario("edit", "test", GameContentSnapshot.ScenarioKind.SANDBOX, map),
            )
        ))
        with(fixture) {
            scripts.execute("open('sandboxOptions.rml', '$map'); showSandboxMapSelect(); showMaps()")
            assertTrue("sandboxOptions.rml" in markup.getValue("mapHolder"))
            scripts.execute("backOrClose(); loadConfigAndStartNewSandbox(mode); loadConfigAndStartNew(mode)")
            assertEquals(listOf(GameContentRequest.StartScenario("edit", 2),
                GameContentRequest.StartScenario("play", 2)), requests)
        }
    }

    @Test
    fun rejectedNavigationRetainsPreviousModeAndHistory() {
        val fixture = DocumentFixture(GameContentSnapshot())
        with(fixture) {
            scripts.execute("open('levelSelect.rml', 'maps/normal')")
            assertThrows(IllegalStateException::class.java) { scripts.execute("openIfNotDemo('missing.rml', 'bad')") }
            assertEquals("maps/normal", scripts.evaluate("mode"))
            scripts.execute("backOrClose()")
            assertEquals("maps/skirmish", scripts.evaluate("mode"))
        }
    }

    @Test
    fun usesScenarioIdsForCampaignAndRestoresListModeOnBack() {
        val map = "maps/normal/l010;[demo]mission_1.tmx"
        val scenario = GameContentSnapshot.Scenario("campaign:1", "第一关", GameContentSnapshot.ScenarioKind.CAMPAIGN, map)
        val fixture = DocumentFixture(GameContentSnapshot(
            capabilities = setOf(GameContentCapability.SCENARIOS),
            scenarios = listOf(scenario),
        ))
        with(fixture) {
            scripts.execute("open('levelSelect.rml', 'maps/normal'); showMaps()")
            assertTrue("第一关" in markup.getValue("mapHolder"))
            scripts.execute("open('levelOptions.rml', '$map'); showLevelOptions()")
            assertEquals("第一关", scripts.evaluate("getHTMLMapNameFromPath(mode)"))
            assertEquals("thumbnail:assets:maps/normal/l010;[demo]mission_1_map.png", scripts.evaluate("getMapThumbnail(mode)"))
            scripts.execute("loadConfigAndStartNew(mode)")
            assertEquals(listOf(GameContentRequest.StartScenario("campaign:1", 2)), requests)
            assertThrows(IllegalArgumentException::class.java) { scripts.execute("loadConfigAndStartNew('../other.tmx')") }
            scripts.execute("backOrClose(); showMaps()")
            assertEquals("maps/normal", scripts.evaluate("mode"))
            assertTrue("第一关" in markup.getValue("mapHolder"))
            assertEquals(1, requests.size)
        }
    }

    @Test
    fun filtersAndSavesModsWithoutLosingHiddenChoices() {
        val fixture = DocumentFixture(GameContentSnapshot(
            capabilities = setOf(GameContentCapability.MODS, GameContentCapability.CHANGE_MODS),
            mods = listOf(GameContentSnapshot.Mod("a'1", "A & B", true, true),
                GameContentSnapshot.Mod("b", "Other", false, false)),
        ))
        with(fixture) {
            assertEquals("hide", scripts.evaluate("hideUnless(hasWorkshopSupport())"))
            scripts.execute("mods.loadMods()")
            assertTrue("A &amp; B" in markup.getValue("modList"))
            assertTrue("Other" in markup.getValue("modList"))
            assertEquals("true", getAttribute("mod-0", "checked"))
            setAttribute("mod-0", "checked", "false")
            scripts.execute("mods.setModFilter('Other')")
            assertFalse("A &amp;" in markup.getValue("modList"))
            setAttribute("mod-1", "checked", "true")
            scripts.execute("mods.saveMods(); mods.loadMods()")
            assertEquals(listOf(GameContentRequest.SetModEnabled("a'1", false),
                GameContentRequest.SetModEnabled("b", true)), requests)
        }
    }

    @Test
    fun waitsForSettingsBeforeReturning() {
        with(DocumentFixture(GameContentSnapshot())) {
            markup["body"] = "<input data-settings id='aiDifficulty'/>"
            markup["aiDifficulty"] = ""
            scripts.execute("loadSettings()")
            setAttribute("aiDifficulty", "value", "3")
            scripts.execute("saveSettings();back()")
            scripts.execute("saveSettings();back()")
            scripts.update(0f)
            assertEquals(1, commands.size)
            assertEquals(0, backs)
            finishSave(CommandResult.Rejected("保存失败"))
            scripts.update(0f)
            assertEquals(listOf("保存失败"), rejections)
            assertEquals("3", getAttribute("aiDifficulty", "value"))
            assertEquals(0, backs)
            scripts.execute("saveSettings();back()")
            finishSave(CommandResult.Success)
            scripts.update(0f)
            scripts.update(0f)
            assertEquals(1, backs)
            scripts.execute("saveSettings();back()")
            scripts.documentLoaded("mainMenu.rml")
            finishSave(CommandResult.Success)
            scripts.update(0f)
            assertEquals(1, backs)
        }
    }

    private class DocumentFixture(val data: GameContentSnapshot) : OriginalUiScriptHost, GameClient, GameContent {
        val requests = mutableListOf<GameContentRequest>()
        var backs = 0
        lateinit var finishSave: (CommandResult) -> Unit
        val commands = mutableListOf<GameCommand>()
        val rejections = mutableListOf<String>()
        val markup = mutableMapOf(
            "mapTemplateHolder" to """<button onclick="_ONCLICK_">_NAME_<img src="_IMG_"/></button>""",
            "modTemplate" to """<label for="_ID_">_NAME_</label><input id="_ID_" type="checkbox"/>""",
        )
        private val attributes = mutableMapOf<Pair<String, String>, String>()
        val scripts = OriginalGameScripts(this, this, { name, _ ->
            if (name == "back") backs++ else check(name in setOf("open", "backOrClose")) { name }
        }, { rejections += it })

        override fun snapshot() = GameSnapshot(maps = listOf(GameMap("maps/skirmish/test.tmx", "test")),
            settings = listOf(GameSetting("aiDifficulty", "AI", "2", SettingKind.NUMBER)))
        override fun submit(command: GameCommand, completion: (CommandResult) -> Unit) {
            commands += command
            if (command is GameCommand.ApplySettings) finishSave = completion else completion(CommandResult.Success)
        }
        override fun subscribe(listener: GameListener) = Subscription {}
        override fun content() = data
        override fun request(request: GameContentRequest, completion: (GameContentResult) -> Unit) {
            requests += request
            completion(GameContentResult.Success)
        }
        override fun openDocument(path: String) = Unit
        override fun getInnerRml(elementId: String) = markup[elementId]
        override fun setInnerRml(elementId: String, rml: String) { markup[elementId] = rml }
        override fun getAttribute(elementId: String, name: String) = attributes[elementId to name]
        override fun setAttribute(elementId: String, name: String, value: String) {
            if (name == "checked" && value == "false") {
                attributes.remove(elementId to name)
            } else {
                attributes[elementId to name] = value
            }
        }
    }

    @Test
    fun preservesTemplateAndEscapedNavigationAcrossRefreshes() {
        val id = "maps/skirmish/quote'\\&\"<map>_IMG_.tmx"
        val title = "<button onclick='bad()'> & _ONCLICK_"
        val template = """<div class="map "><button onclick="_ONCLICK_" class="openButton"><img class="mapImage" src="_IMG_"/><div class="mapText">_NAME_</div></button><button onclick="_ONCLICKEDIT_" class="editButton">...</button></div>"""
        val contents = mutableMapOf("mapTemplateHolder" to template, "mapHolder" to "")
        val attributes = mutableMapOf("class" to "existing savesOnly")
        val dom = object : OriginalUiScriptHost {
            override fun openDocument(path: String) = Unit
            override fun getInnerRml(elementId: String) = contents[elementId]
            override fun setInnerRml(elementId: String, rml: String) { contents[elementId] = rml }
            override fun getAttribute(elementId: String, name: String) = attributes[name]
            override fun setAttribute(elementId: String, name: String, value: String) { attributes[name] = value }
        }
        val maps = listOf(GameMap(id, title)) + (1..19).map { GameMap("maps/skirmish/$it.tmx", "$it") }
        val client = object : GameClient {
            override fun snapshot() = GameSnapshot(maps = maps)
            override fun subscribe(listener: GameListener) = Subscription {}
            override fun submit(command: GameCommand, completion: (CommandResult) -> Unit) =
                error("Selecting a map must first open the original options page")
        }
        val calls = mutableListOf<Pair<String, List<Any?>>>()
        val scripts = OriginalGameScripts(client, dom, { name, args -> calls += name to args }, { error(it) })
        repeat(2) { scripts.execute("showMaps()") }
        assertEquals(template, contents["mapTemplateHolder"])
        assertEquals("existing notSavesOnly", attributes["class"])
        val tree = DocumentBuilderFactory.newInstance().newDocumentBuilder()
            .parse(InputSource(StringReader("<root>${contents.getValue("mapHolder")}</root>")))
        val buttons = tree.getElementsByTagName("button")
        val images = tree.getElementsByTagName("img")
        assertEquals(40, buttons.length)
        assertEquals(title, (tree.getElementsByTagName("div").item(1) as Element).textContent)
        assertEquals("thumbnail:assets:" + id.replace(".tmx", "") + "_map.png", (images.item(0) as Element).getAttribute("src"))
        assertEquals("thumbnail:assets:maps/skirmish/18_map.png", (images.item(18) as Element).getAttribute("src"))
        assertEquals("lazy:thumbnail:assets:maps/skirmish/19_map.png", (images.item(19) as Element).getAttribute("src"))
        assertEquals("", (buttons.item(1) as Element).getAttribute("onclick"))
        scripts.execute((buttons.item(0) as Element).getAttribute("onclick"))
        assertEquals(listOf("open" to listOf("levelOptions.rml", id)), calls)
    }
}
