package kim.der.relaycn.rwframework.pe

import java.nio.ByteBuffer
import java.nio.ByteOrder.LITTLE_ENDIAN
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

class AndroidResourceTableTest {
    @Test
    @DisplayName("标准 APK 直接保留链接资源表并拒绝错误包 ID")
    fun preservesLinkedTableForStandardApk() {
        val original = table(pool("原版"), resourcePackage(0x7f, 0, 0))
        val linked = table(pool("新增", "图像路径"), resourcePackage(0x7f, 1, 0))
        assertArrayEquals(linked, AndroidResourceTable.preserve(original, linked))
        assertThrows(IllegalArgumentException::class.java) {
            AndroidResourceTable.preserve(original, table(pool("错误包"), resourcePackage(0x17, 0, 0)))
        }
    }

    @Test
    @DisplayName("保留辅助资源包并重定位简单值和复合值中的字符串")
    fun preservesAuxiliaryPackageAndRelocatesStrings() {
        val auxiliary = resourcePackage(0x17, 0, 1)
        val linkedApp = resourcePackage(0x7f, 1, 0)
        val original = table(pool("原文", "译文"), resourcePackage(0x7f, 0, 1), auxiliary)
        val linked = table(pool("新资源", "图像路径"), linkedApp)
        val result = AndroidResourceTable.preserve(original, linked)
        val data = buffer(result)
        assertEquals(result.size, data.getInt(4))
        assertEquals(2, data.getInt(8))
        assertEquals(listOf("原文", "译文", "新资源", "图像路径"), strings(result, 12))
        val appStart = 12 + data.getInt(16)
        val expectedApp = linkedApp.copyOf()
        // 已知测试夹具布局；只允许改写这两个 TYPE_STRING 值，整数值和资源 ID 保持原样。
        buffer(expectedApp).putInt(288 + 44, 3).putInt(288 + 72, 2)
        assertArrayEquals(expectedApp, result.copyOfRange(appStart, appStart + linkedApp.size))
        assertArrayEquals(auxiliary, result.copyOfRange(appStart + linkedApp.size, result.size))
        assertArrayEquals(original, table(pool("原文", "译文"), resourcePackage(0x7f, 0, 1), auxiliary))
        assertArrayEquals(linked, table(pool("新资源", "图像路径"), linkedApp))
    }

    @Test
    @DisplayName("拒绝不支持的资源表布局和无效字符串索引")
    fun rejectsUnsupportedResourceLayouts() {
        val original = table(pool("旧"), resourcePackage(0x7f, 0, 0), resourcePackage(0x17, 0, 0))
        val sparse = resourcePackage(0x7f, 0, 0).also { it[288 + 9] = 1 }
        assertThrows(IllegalArgumentException::class.java) { AndroidResourceTable.preserve(original, table(pool("新"), sparse)) }
        val invalidIndex = resourcePackage(0x7f, 9, 0)
        assertThrows(IllegalArgumentException::class.java) { AndroidResourceTable.preserve(original, table(pool("新"), invalidIndex)) }
        val styled = pool("新").also { buffer(it).putInt(12, 1) }
        assertThrows(IllegalArgumentException::class.java) { AndroidResourceTable.preserve(original, table(styled, resourcePackage(0x7f, 0, 0))) }
    }

    private fun table(vararg chunks: ByteArray): ByteArray = buffer(ByteArray(12)).apply {
        putShort(0, 2); putShort(2, 12); putInt(4, 12 + chunks.sumOf { it.size }); putInt(8, chunks.size - 1)
    }.array() + chunks.reduce(ByteArray::plus)

    private fun pool(vararg strings: String): ByteArray {
        val text = strings.map { value ->
            val bytes = value.toByteArray(Charsets.UTF_8)
            byteArrayOf(value.length.toByte(), bytes.size.toByte()) + bytes + byteArrayOf(0)
        }
        val start = 28 + strings.size * 4
        val length = start + text.sumOf { it.size }
        val bytes = ByteArray((length + 3) / 4 * 4)
        buffer(bytes).apply {
            putShort(0, 1); putShort(2, 28); putInt(4, bytes.size)
            putInt(8, strings.size); putInt(16, 0x100); putInt(20, start)
            var cursor = start
            text.forEachIndexed { index, value -> putInt(28 + index * 4, cursor - start); value.copyInto(bytes, cursor); cursor += value.size }
        }
        return bytes
    }

    private fun resourcePackage(id: Int, simple: Int, bag: Int): ByteArray {
        val bytes = ByteArray(288 + 100)
        buffer(bytes).apply {
            putShort(0, 0x200); putShort(2, 288); putInt(4, bytes.size); putInt(8, id)
            position(288)
            putShort(0x201); putShort(20); putInt(100); putInt(1); putInt(3); putInt(32)
            putInt(0); putInt(16); putInt(44)
            putShort(8); putShort(0); putInt(0); putShort(8); put(0); put(3); putInt(simple)
            putShort(16); putShort(1); putInt(1); putInt(0); putInt(1)
            putInt(0x01000000); putShort(8); put(0); put(3); putInt(bag)
            putShort(8); putShort(0); putInt(2); putShort(8); put(0); put(0x10); putInt(12345)
        }
        return bytes
    }

    private fun strings(bytes: ByteArray, offset: Int): List<String> {
        val data = buffer(bytes)
        return (0 until data.getInt(offset + 8)).map {
            val start = offset + data.getInt(offset + 20) + data.getInt(offset + 28 + it * 4)
            String(bytes, start + 2, bytes[start + 1].toInt() and 255, Charsets.UTF_8)
        }
    }
    private fun buffer(bytes: ByteArray) = ByteBuffer.wrap(bytes).order(LITTLE_ENDIAN)
}
