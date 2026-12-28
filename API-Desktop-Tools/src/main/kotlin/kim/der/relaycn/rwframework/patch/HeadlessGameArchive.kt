package kim.der.relaycn.rwframework.patch

import java.io.ByteArrayOutputStream
import java.nio.file.Files
import java.nio.file.Path
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/** 为关闭渲染的 1.15 宿主移除桌面入口、音视频实现和平台库，保留游戏逻辑、资源及许可证。 */
object HeadlessGameArchive {
    private const val DESKTOP = "com/corrodinggames/rts/java/"
    // 视图及其菜单、HTTP 工厂、输入映射均可独立于 Slick 加载。
    private val adapters = setOf("d.class", "h.class", "k.class", "v.class")
    private val desktopReference = Regex("${DESKTOP}([a-zA-Z0-9_$/]+)")

    /** 参数依次为原版库 ZIP 和无头库 ZIP。保留类仍引用已删除类型时终止构建。 */
    @JvmStatic fun main(args: Array<String>) {
        require(args.size == 2) { "Expected desktop archive and headless archive" }
        val input = Path.of(args[0])
        val output = Path.of(args[1])
        require(!Files.exists(output) || !Files.isSameFile(input, output)) { "Cannot overwrite the desktop archive" }
        ZipFile(input.toFile()).use { zip ->
            val game = requireNotNull(zip.getEntry("game-lib.jar")) { "Missing game-lib.jar" }
            val bytes = ZipInputStream(zip.getInputStream(game)).use(::stripDesktop)
            Files.createDirectories(output.toAbsolutePath().parent)
            ZipOutputStream(Files.newOutputStream(output)).use { result ->
                for (entry in zip.entries().asSequence()) {
                    if (entry.name == "lwjgl.jar" || entry.name == "slick.jar") continue
                    result.putNextEntry(ZipEntry(entry.name).apply { time = 0 })
                    if (entry.name == game.name) result.write(bytes)
                    else zip.getInputStream(entry).use { it.copyTo(result) }
                    result.closeEntry()
                }
            }
        }
    }

    private fun stripDesktop(source: ZipInputStream): ByteArray {
        val bytes = ByteArrayOutputStream()
        ZipOutputStream(bytes).use { jar ->
            while (true) {
                val name = source.nextEntry?.name ?: break
                if (name.startsWith(DESKTOP) && name.removePrefix(DESKTOP) !in adapters) continue
                val data = source.readBytes()
                if (name.endsWith(".class")) {
                    // 同时检查方法体和声明，避免签名可编译但在房间首次执行时才发现缺类。
                    val constants = data.toString(Charsets.ISO_8859_1)
                    require("org/lwjgl/" !in constants && "org/newdawn/slick/" !in constants &&
                        desktopReference.findAll(constants).all { "${it.groupValues[1]}.class" in adapters }) {
                        "Desktop dependency in $name"
                    }
                }
                jar.putNextEntry(ZipEntry(name).apply { time = 0 })
                jar.write(data)
                jar.closeEntry()
            }
        }
        return bytes.toByteArray()
    }
}
