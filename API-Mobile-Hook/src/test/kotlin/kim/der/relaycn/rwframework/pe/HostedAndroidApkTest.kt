package kim.der.relaycn.rwframework.pe

import java.nio.ByteBuffer
import java.nio.ByteOrder.LITTLE_ENDIAN
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

class HostedAndroidApkTest {
    private val strings = listOf("manifest", "package", "com.corrodinggames.rts", "uses-sdk", "minSdkVersion",
        "application", "activity", "name", "com.corrodinggames.rts.appFramework.IntroScreen", "screenOrientation",
        "exported", "configChanges", "intent-filter", "action", "android.intent.action.MAIN", "category",
        "android.intent.category.LAUNCHER", "provider", "authorities", "com.corrodinggames.rts.fileProvider",
        ".appFramework.MainMenuActivity", "http://schemas.android.com/apk/res/android")

    @Test
    @DisplayName("选择页保留唯一启动过滤器且游戏入口与原组件独立保留")
    fun preservesLauncherAndAddsSeparateGameActivity() {
        val source = fixture()
        val patched = HostedAndroidApk.patchManifest(source, "example.game")
        val root = parse(patched)
        assertEquals("example.game", root.attributes["package"])
        assertEquals("21", root.children.single { it.name == "uses-sdk" }.attributes["minSdkVersion"])
        val query = root.children.single { it.name == "queries" }.children.single().children.single()
        assertEquals("kim.der.relaycn.rwframework.CONFIGURE_PLUGIN", query.attributes["name"])
        val application = root.children.single { it.name == "application" }
        val activities = application.children.filter { it.name == "activity" }.associateBy { it.attributes["name"] }
        assertEquals(3, activities.size)
        val picker = activities.getValue("kim.der.relaycn.rwgdx.host.PluginPickerActivity")
        val host = activities.getValue("kim.der.relaycn.rwgdx.host.RwGdxActivity")
        assertTrue(host.children.isEmpty())
        assertEquals(listOf("android.intent.action.MAIN", "android.intent.category.LAUNCHER"),
            picker.children.single().children.map { it.attributes.getValue("name") })
        for (activity in listOf(picker, host)) {
            assertEquals("1", activity.attributes["exported"])
            assertEquals("0", activity.attributes["screenOrientation"])
            assertEquals("1152", activity.attributes["configChanges"])
        }
        assertTrue("com.corrodinggames.rts.appFramework.MainMenuActivity" in activities)
        assertEquals("example.game.fileProvider", application.children.single { it.name == "provider" }
            .attributes["authorities"])
        assertArrayEquals(fixture(), source)
    }

    private fun fixture(): ByteArray {
        val chunks = listOf(pool(), start("manifest", "package" to "com.corrodinggames.rts"),
            start("uses-sdk", "minSdkVersion" to 14), end("uses-sdk"), start("application"),
            start("activity", "name" to "com.corrodinggames.rts.appFramework.IntroScreen",
                "screenOrientation" to 1, "exported" to 1, "configChanges" to 1152),
            start("intent-filter"), start("action", "name" to "android.intent.action.MAIN"), end("action"),
            start("category", "name" to "android.intent.category.LAUNCHER"), end("category"),
            end("intent-filter"), end("activity"),
            start("activity", "name" to ".appFramework.MainMenuActivity"), end("activity"),
            start("provider", "authorities" to "com.corrodinggames.rts.fileProvider"), end("provider"),
            end("application"), end("manifest"))
        return buffer(8).apply { putShort(3); putShort(8); putInt(8 + chunks.sumOf { it.size }) }.array() +
            chunks.reduce(ByteArray::plus)
    }

    private fun pool(): ByteArray {
        val text = strings.map { byteArrayOf(it.length.toByte(), it.length.toByte()) + it.toByteArray() + byteArrayOf(0) }
        val start = 28 + strings.size * 4
        val data = buffer((start + text.sumOf { it.size } + 3) / 4 * 4)
        data.putShort(0, 1); data.putShort(2, 28); data.putInt(4, data.capacity())
        data.putInt(8, strings.size); data.putInt(16, 0x100); data.putInt(20, start)
        var cursor = start
        text.forEachIndexed { index, bytes ->
            data.putInt(28 + index * 4, cursor - start)
            bytes.copyInto(data.array(), cursor); cursor += bytes.size
        }
        return data.array()
    }

    private fun start(name: String, vararg attributes: Pair<String, Any>): ByteArray =
        buffer(36 + attributes.size * 20).apply {
            putShort(0x102); putShort(16); putInt(capacity()); putInt(0); putInt(-1)
            putInt(-1); putInt(strings.indexOf(name)); putShort(20); putShort(20)
            putShort(attributes.size.toShort()); putShort(0); putShort(0); putShort(0)
            attributes.forEach { (key, value) ->
                val encoded = if (value is String) strings.indexOf(value) else value as Int
                putInt(if (key == "package") -1 else strings.lastIndex); putInt(strings.indexOf(key))
                putInt(if (value is String) encoded else -1); putShort(8); put(0)
                put(if (value is String) 3 else 0x10); putInt(encoded)
            }
        }.array()

    private fun end(name: String) = buffer(24).apply {
        putShort(0x103); putShort(16); putInt(24); putInt(0); putInt(-1); putInt(-1); putInt(strings.indexOf(name))
    }.array()

    private class Node(val name: String, val attributes: Map<String, String>, val children: MutableList<Node> = mutableListOf())

    private fun parse(bytes: ByteArray): Node {
        val data = ByteBuffer.wrap(bytes).order(LITTLE_ENDIAN)
        assertEquals(bytes.size, data.getInt(4))
        val poolStart = 8
        val values = (0 until data.getInt(poolStart + 8)).map { index ->
            val start = poolStart + data.getInt(poolStart + 20) + data.getInt(poolStart + 28 + index * 4)
            String(bytes, start + 2, bytes[start + 1].toInt() and 255, Charsets.UTF_8)
        }
        val stack = mutableListOf(Node("root", emptyMap()))
        var offset = 8 + data.getInt(12)
        while (offset < bytes.size) {
            when (data.getShort(offset).toInt()) {
                0x102 -> {
                    val attributes = (0 until data.getShort(offset + 28).toInt()).associate { index ->
                        val at = offset + 36 + index * 20
                        values[data.getInt(at + 4)] to if (data.get(at + 15).toInt() == 3) values[data.getInt(at + 16)]
                            else data.getInt(at + 16).toString()
                    }
                    val node = Node(values[data.getInt(offset + 20)], attributes)
                    stack.last().children.add(node); stack.add(node)
                }
                0x103 -> assertEquals(values[data.getInt(offset + 20)], stack.removeAt(stack.lastIndex).name)
            }
            offset += data.getInt(offset + 4)
        }
        assertEquals(1, stack.size)
        return stack.single().children.single()
    }

    private fun buffer(size: Int) = ByteBuffer.allocate(size).order(LITTLE_ENDIAN)
}
