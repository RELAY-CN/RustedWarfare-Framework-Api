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
