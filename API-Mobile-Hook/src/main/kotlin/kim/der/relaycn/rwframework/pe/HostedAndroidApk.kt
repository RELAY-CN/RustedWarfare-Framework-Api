package kim.der.relaycn.rwframework.pe

import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder.LITTLE_ENDIAN
import java.nio.file.Files
import java.nio.file.Path
import java.security.MessageDigest
import java.util.HexFormat
import java.util.zip.ZipFile

/** 保留原资源 ID 与游戏类，替换安装包标识、分享 authority、宿主入口及最低平台版本。 */
object HostedAndroidApk {
    private const val ORIGINAL = "7a4d5b042e2f07529ac041e06000efa6387dd8694ec3d128ec48e0604c467dda"
    private const val OLD_ACTIVITY = "com.corrodinggames.rts.zx.appFramework.IntroScreen"
    private const val ACTIVITY = "kim.der.relaycn.rwgdx.host.RwGdxActivity"
    private const val ORIGINAL_PACKAGE = "com.corrodinggames.rts.zx"

    @JvmStatic fun main(args: Array<String>) {
        require(args.size == 3) { "Expected original APK, output directory and application ID" }
        val applicationId = args[2]
        require(applicationId.matches(Regex("[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z][a-zA-Z0-9_]*)+"))) { "Invalid application ID" }
        val apk = Path.of(args[0]).toRealPath()
        val output = Path.of(args[1]).toAbsolutePath().normalize()
        val digest = MessageDigest.getInstance("SHA-256")
        Files.newInputStream(apk).use { input ->
            val buffer = ByteArray(65536)
            while (true) { val read = input.read(buffer); if (read < 0) break; digest.update(buffer, 0, read) }
        }
        check(HexFormat.of().formatHex(digest.digest()) == ORIGINAL) { "Unsupported Android APK SHA-256" }
        Files.createDirectories(output)
        ZipFile(apk.toFile()).use { zip ->
            val manifest = zip.getInputStream(zip.getEntry("AndroidManifest.xml")).use { it.readBytes() }
            Files.write(output.resolve("AndroidManifest.xml"), patchManifest(manifest, applicationId))
            zip.getInputStream(zip.getEntry("classes.dex")).use { input ->
                Files.write(output.resolve("classes.dex"), ShareAuthority.patch(input.readBytes(), applicationId))
            }
        }
        println("Android 1.15-ZX: $applicationId, official libGDX Activity, minSdk 21, original resource IDs and engine DEX retained")
    }

    internal fun patchManifest(source: ByteArray, applicationId: String): ByteArray {
        val input = ByteBuffer.wrap(source).order(LITTLE_ENDIAN)
        require(input.getShort(0).toInt() == 3 && input.getInt(4) == source.size) { "Invalid binary Android Manifest" }
        val chunks = mutableListOf<ByteArray>()
        var strings = emptyList<String>()
        var activityIndex = -1
        var applicationIndex = -1
        var authorityIndex = -1
        var componentNames = emptyMap<String, Int>()
        var launchers = 0
        var packages = 0
        var providers = 0
        var sdk = 0
        var offset = input.getShort(2).toInt()
        while (offset < source.size) {
            val type = input.getShort(offset).toInt() and 0xffff
            val size = input.getInt(offset + 4)
            require(size >= 8 && offset + size <= source.size) { "Invalid XML chunk" }
            var chunk = source.copyOfRange(offset, offset + size)
            if (type == 1) {
                check(strings.isEmpty()) { "Multiple XML string pools" }
                val pool = StringPool(chunk)
                strings = pool.strings
                activityIndex = strings.size
                applicationIndex = activityIndex + 1
                authorityIndex = activityIndex + 2
                val relativeNames = strings.filter { it.startsWith(".") }.distinct()
                componentNames = relativeNames.mapIndexed { index, name -> name to activityIndex + 3 + index }.toMap()
                (listOf(ACTIVITY, applicationId, "$applicationId.fileProvider") + relativeNames.map { ORIGINAL_PACKAGE + it }).forEach {
                    chunk = StringPool(chunk).append(it)
                }
            } else if (type == 0x102) {
                check(activityIndex >= 0) { "Missing XML string pool" }
                val node = ByteBuffer.wrap(chunk).order(LITTLE_ENDIAN)
                val header = node.getShort(2).toInt() and 0xffff
                val element = strings[node.getInt(header + 4)]
                val start = header + (node.getShort(header + 8).toInt() and 0xffff)
                val stride = node.getShort(header + 10).toInt() and 0xffff
                val count = node.getShort(header + 12).toInt() and 0xffff
                val attributes = (0 until count).map { start + it * stride }
                require(stride >= 20 && start + count * stride <= chunk.size)
                fun name(at: Int) = strings[node.getInt(at + 4)]
                fun replace(at: Int, index: Int) {
                    node.putInt(at + 8, index); node.putInt(at + 16, index)
                }
                if (element == "manifest") attributes.firstOrNull { name(it) == "package" }?.let {
                    check(strings[node.getInt(it + 16)] == ORIGINAL_PACKAGE) { "Unexpected original package" }
                    replace(it, applicationIndex); packages++
                }
                // 包名变更不能改变原 DEX 的类名；相对组件名必须先展开。
                if (element in setOf("application", "activity", "provider", "service", "receiver")) {
                    attributes.firstOrNull { name(it) == "name" && node.get(it + 15).toInt() == 3 }?.let {
                        componentNames[strings[node.getInt(it + 16)]]?.let { index -> replace(it, index) }
                    }
                }
                if (element == "provider") attributes.firstOrNull { name(it) == "authorities" }?.let {
                    check(strings[node.getInt(it + 16)] == "$ORIGINAL_PACKAGE.fileProvider") { "Unexpected provider authority" }
                    replace(it, authorityIndex); providers++
                }
                if (element == "activity") {
                    val attribute = attributes.firstOrNull {
                        name(it) == "name" && node.get(it + 15).toInt() == 3 && node.getInt(it + 16) == strings.indexOf(OLD_ACTIVITY)
                    }
                    if (attribute != null) {
                        node.putInt(attribute + 8, activityIndex); node.putInt(attribute + 16, activityIndex)
                        attributes.firstOrNull { name(it) == "screenOrientation" }?.let {
                            node.putInt(it + 8, -1); node.put(it + 15, 0x10); node.putInt(it + 16, 0)
                        }
                        launchers++
                    }
                }
                if (element == "uses-sdk") attributes.firstOrNull { name(it) == "minSdkVersion" }?.let {
                    node.putInt(it + 8, -1); node.put(it + 15, 0x10); node.putInt(it + 16, 21); sdk++
                }
            }
            chunks.add(chunk); offset += size
        }
        check(launchers == 1 && sdk == 1 && packages == 1 && providers == 1) {
            "Expected one launcher, minimum SDK, package and file provider"
        }
        val headerSize = input.getShort(2).toInt() and 0xffff
        val result = ByteArrayOutputStream().apply { write(source, 0, headerSize); chunks.forEach(::write) }.toByteArray()
        ByteBuffer.wrap(result).order(LITTLE_ENDIAN).putInt(4, result.size)
        return result
    }

    private class StringPool(private val bytes: ByteArray) {
        private val data = ByteBuffer.wrap(bytes).order(LITTLE_ENDIAN)
        private val header = data.getShort(2).toInt() and 0xffff
        private val count = data.getInt(8)
        private val styles = data.getInt(12)
        private val utf8 = data.getInt(16) and 0x100 != 0
        private val start = data.getInt(20)
        private val styleStart = data.getInt(24)
        val strings = (0 until count).map { index ->
            val cursor = intArrayOf(start + data.getInt(header + index * 4))
            if (utf8) {
                length8(cursor); val size = length8(cursor)
                String(bytes, cursor[0], size, Charsets.UTF_8)
            } else {
                val size = length16(cursor)
                String(bytes, cursor[0], size * 2, Charsets.UTF_16LE)
            }
        }
        private fun length8(cursor: IntArray): Int {
            val first = bytes[cursor[0]++].toInt() and 255
            return if (first and 0x80 == 0) first else ((first and 0x7f) shl 8) or (bytes[cursor[0]++].toInt() and 255)
        }
        private fun length16(cursor: IntArray): Int {
            val first = data.getShort(cursor[0]).toInt() and 65535; cursor[0] += 2
            return if (first and 0x8000 == 0) first else {
                val next = data.getShort(cursor[0]).toInt() and 65535; cursor[0] += 2
                ((first and 0x7fff) shl 16) or next
            }
        }
        fun append(value: String): ByteArray {
            // 新增索引而非修改旧字符串，避免改变其他节点共享的池条目。
            val encoded = if (utf8) {
                val body = value.toByteArray(Charsets.UTF_8)
                require(value.length < 128 && body.size < 128)
                byteArrayOf(value.length.toByte(), body.size.toByte()) + body + byteArrayOf(0)
            } else {
                require(value.length < 0x8000)
                byteArrayOf(value.length.toByte(), (value.length ushr 8).toByte()) + value.toByteArray(Charsets.UTF_16LE) + byteArrayOf(0, 0)
            }
            val end = if (styleStart == 0) bytes.size else styleStart
            val text = bytes.copyOfRange(start, end) + encoded
            val padding = (4 - text.size % 4) % 4
            val newStart = start + 4
            val newStyleStart = if (styleStart == 0) 0 else newStart + text.size + padding
            val result = ByteArrayOutputStream().apply {
                write(bytes, 0, header + count * 4)
                write(ByteBuffer.allocate(4).order(LITTLE_ENDIAN).putInt(end - start).array())
                write(bytes, header + count * 4, start - header - count * 4)
                write(text); write(ByteArray(padding))
                if (styleStart != 0) write(bytes, styleStart, bytes.size - styleStart)
            }.toByteArray()
            ByteBuffer.wrap(result).order(LITTLE_ENDIAN).apply {
                putInt(4, result.size); putInt(8, count + 1)
                putInt(16, getInt(16) and 1.inv()) // 追加条目后不再声明字典排序。
                putInt(20, newStart); putInt(24, newStyleStart)
            }
            check(styles >= 0)
            return result
        }
    }
}
