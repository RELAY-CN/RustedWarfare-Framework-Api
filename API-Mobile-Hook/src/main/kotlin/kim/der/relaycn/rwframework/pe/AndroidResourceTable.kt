package kim.der.relaycn.rwframework.pe

import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder.LITTLE_ENDIAN
import java.nio.file.Files
import java.nio.file.Path
import java.util.zip.ZipFile

/** 保留附加资源包的全部字节和原全局字符串索引，重定位 AAPT2 新增的应用资源。 */
object AndroidResourceTable {
    /**
     * 从两个 APK 读取资源表，保留原附加包并写出合并后的 resources.arsc。
     *
     * 写出时直接覆盖目标文件；本入口不执行 APK 组装或签名。
     *
     * @param args 原 APK、aapt2 链接 APK、输出 resources.arsc 三个路径
     * @throws IllegalArgumentException 参数数量、资源表布局或编码的显式校验失败
     * @throws IndexOutOfBoundsException 损坏或截断的资源表导致字段读取越界
     * @throws IllegalStateException 任一 APK 缺少 resources.arsc
     * @throws NoSuchElementException 任一表缺少必需字符串池
     * @throws java.io.IOException 打开 APK 或写出资源表失败
     */
    @JvmStatic fun main(args: Array<String>) {
        require(args.size == 3) { "Expected original APK, linked APK and output resources.arsc" }
        fun read(path: String) = ZipFile(path).use { zip ->
            zip.getInputStream(checkNotNull(zip.getEntry("resources.arsc"))).use { it.readBytes() }
        }
        val result = preserve(read(args[0]), read(args[1]))
        val output = Path.of(args[2])
        Files.createDirectories(output.toAbsolutePath().parent)
        Files.write(output, result)
        println("Retained original auxiliary resource packages: ${result.size} bytes")
    }

    /**
     * 保留原附加资源包及字符串索引，并重定位链接后应用包的全局字符串引用。
     *
     * 原表没有附加包时返回 linked 的副本；需要合并时拒绝 sparse、offset16、compact 条目和带样式字符串池。
     *
     * @param original 原 APK 的资源表
     * @param linked aapt2 输出的资源表，必须恰含一个 ID 为 0x7f 的应用包
     * @return 独立的合并资源表字节，不修改输入数组
     * @throws IllegalArgumentException 块、条目、字符串引用或编码的显式校验失败，或所需块重复
     * @throws IndexOutOfBoundsException 损坏或截断的资源表导致字段读取越界
     * @throws NoSuchElementException 缺少必需字符串池
     */
    internal fun preserve(original: ByteArray, linked: ByteArray): ByteArray {
        val old = chunks(original, 2)
        val added = chunks(linked, 2)
        val originalPool = old.single { u16(it, 0) == 1 }
        val linkedPool = added.single { u16(it, 0) == 1 }
        val offset = i32(originalPool, 8)
        val count = i32(linkedPool, 8)
        val auxiliary = old.filter { u16(it, 0) == 0x200 && i32(it, 8) != 0x7f }
        require(added.count { u16(it, 0) == 0x200 } == 1) { "Expected one linked application package" }
        val app = added.single { u16(it, 0) == 0x200 }.copyOf()
        require(i32(app, 8) == 0x7f)
        // 标准 APK 没有附加包，无需重定位；保留 aapt2 已链接的表及其字符串索引。
        if (auxiliary.isEmpty()) return linked.copyOf()
        var position = u16(app, 2)
        while (position < app.size) {
            val size = checkedSize(app, position)
            if (u16(app, position) == 0x201) {
                val header = u16(app, position + 2)
                require((app[position + 9].toInt() and 255) == 0) { "Unsupported sparse or offset16 resource entries" }
                val entries = i32(app, position + 12)
                val start = i32(app, position + 16)
                require(entries >= 0 && header + entries.toLong() * 4 <= start && start <= size)
                val visited = HashSet<Int>()
                repeat(entries) { index ->
                    val relative = i32(app, position + header + index * 4)
                    if (relative != -1 && visited.add(relative)) {
                        require(relative >= 0 && start.toLong() + relative + 8 <= size)
                        val entry = position + start + relative
                        val entrySize = u16(app, entry)
                        val flags = u16(app, entry + 2)
                        require(flags and 8 == 0) { "Unsupported compact resource entry" }
                        if (flags and 1 != 0) {
                            require(entrySize >= 16)
                            val maps = i32(app, entry + 12)
                            require(maps >= 0 && entry.toLong() + entrySize + maps.toLong() * 12 <= position + size)
                            repeat(maps) { relocate(app, entry + entrySize + it * 12 + 4, count, offset) }
                        } else {
                            require(entrySize >= 8 && entry.toLong() + entrySize + 8 <= position + size)
                            relocate(app, entry + entrySize, count, offset)
                        }
                    }
                }
            }
            position += size
        }
        val header = linked.copyOfRange(0, u16(linked, 2))
        val result = ByteArrayOutputStream().apply {
            write(header)
            write(appendPool(originalPool, linkedPool))
            write(app)
            auxiliary.forEach(::write)
        }.toByteArray()
        buffer(result).putInt(4, result.size).putInt(8, 1 + auxiliary.size)
        return result
    }

    private fun relocate(bytes: ByteArray, value: Int, count: Int, offset: Int) {
        require(u16(bytes, value) == 8 && bytes[value + 2] == 0.toByte()) { "Invalid resource value" }
        if (bytes[value + 3] == 3.toByte()) {
            val index = i32(bytes, value + 4)
            require(index in 0 until count) { "Invalid global string reference" }
            buffer(bytes).putInt(value + 4, index + offset)
        }
    }

    private fun appendPool(first: ByteArray, second: ByteArray): ByteArray {
        for (pool in listOf(first, second)) {
            require(u16(pool, 2) == 28 && i32(pool, 12) == 0 && i32(pool, 24) == 0) { "Styled resource string pools are unsupported" }
            require(i32(pool, 16) and 0x101.inv() == 0)
            require(i32(pool, 20) == 28 + 4 * i32(pool, 8))
        }
        require((i32(first, 16) and 0x100) == (i32(second, 16) and 0x100)) { "Resource string encodings differ" }
        val firstCount = i32(first, 8)
        val secondCount = i32(second, 8)
        val firstStart = i32(first, 20)
        val secondStart = i32(second, 20)
        val firstTextSize = first.size - firstStart
        val header = first.copyOfRange(0, 28)
        val result = ByteArrayOutputStream().apply {
            write(header)
            write(first, 28, firstCount * 4)
            repeat(secondCount) { write(buffer(ByteArray(4)).putInt(i32(second, 28 + it * 4) + firstTextSize).array()) }
            // 字符串区按字节搬运，保留翻译资源中的特殊字符和原有索引。
            write(first, firstStart, firstTextSize)
            write(second, secondStart, second.size - secondStart)
        }.toByteArray()
        buffer(result).putInt(4, result.size).putInt(8, firstCount + secondCount)
            .putInt(16, i32(first, 16) and 1.inv()).putInt(20, 28 + 4 * (firstCount + secondCount))
        return result
    }

    private fun chunks(table: ByteArray, type: Int): List<ByteArray> {
        require(table.size >= 12 && u16(table, 0) == type && i32(table, 4) == table.size)
        val result = mutableListOf<ByteArray>()
        var position = u16(table, 2)
        while (position < table.size) {
            val size = checkedSize(table, position)
            result.add(table.copyOfRange(position, position + size))
            position += size
        }
        return result
    }

    private fun checkedSize(bytes: ByteArray, position: Int): Int {
        require(position >= 0 && position + 8 <= bytes.size)
        val size = i32(bytes, position + 4)
        require(size >= 8 && position.toLong() + size <= bytes.size && u16(bytes, position + 2) in 8..size)
        return size
    }
    private fun buffer(bytes: ByteArray) = ByteBuffer.wrap(bytes).order(LITTLE_ENDIAN)
    private fun i32(bytes: ByteArray, at: Int) = buffer(bytes).getInt(at)
    private fun u16(bytes: ByteArray, at: Int) = buffer(bytes).getShort(at).toInt() and 65535
}
