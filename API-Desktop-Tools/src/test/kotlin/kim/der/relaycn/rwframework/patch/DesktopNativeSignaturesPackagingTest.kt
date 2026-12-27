package kim.der.relaycn.rwframework.patch

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.objectweb.asm.ClassReader
import org.objectweb.asm.ClassWriter
import org.objectweb.asm.Opcodes
import org.objectweb.asm.tree.ClassNode
import java.io.ByteArrayOutputStream
import java.nio.file.Files
import java.nio.file.Path
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

class DesktopNativeSignaturesPackagingTest {
    @Test
    fun keepsLastDefinitionAndStripsImplementation(@TempDir dir: Path) {
        val archive = dir.resolve("libs.zip")
        val output = dir.resolve("signatures.jar")
        Files.write(archive, zip("platform.jar" to library(1), "game.jar" to library(2)))
        DesktopNativeSignatures.generate(archive, output)
        ZipFile(output.toFile()).use { jar ->
            assertEquals(listOf("sample/Native.class"), jar.entries().asSequence().map { it.name }.toList())
            val bytes = jar.getInputStream(jar.getEntry("sample/Native.class")).use { it.readBytes() }
            val node = ClassNode()
            ClassReader(bytes).accept(node, 0)
            assertEquals(2, node.fields.single().value)
            assertEquals("()Ljava/lang/String;", node.methods.single().desc)
            assertTrue(node.methods.single().instructions.size() == 0)
            assertFalse(bytes.toString(Charsets.ISO_8859_1).contains("implementation-only"))
        }
    }

    @Test
    fun rejectsEmptyArchiveAndProtectsInput(@TempDir dir: Path) {
        val path = Files.write(dir.resolve("input.zip"), zip("readme.txt" to byteArrayOf()))
        assertThrows(IllegalArgumentException::class.java) { DesktopNativeSignatures.generate(path, path) }
        assertThrows(IllegalArgumentException::class.java) { DesktopNativeSignatures.generate(path, dir.resolve("out.jar")) }
        assertFalse(Files.exists(dir.resolve("out.jar")))
    }

    private fun library(version: Int): ByteArray {
        val writer = ClassWriter(0)
        writer.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, "sample/Native", null, "java/lang/Object", null)
        writer.visitField(Opcodes.ACC_PUBLIC or Opcodes.ACC_STATIC or Opcodes.ACC_FINAL, "VERSION", "I", null, version).visitEnd()
        writer.visitMethod(Opcodes.ACC_PUBLIC, "value", "()Ljava/lang/String;", null, null).apply {
            visitCode()
            visitLdcInsn("implementation-only")
            visitInsn(Opcodes.ARETURN)
            visitMaxs(1, 1)
            visitEnd()
        }
        writer.visitEnd()
        return zip("sample/Native.class" to writer.toByteArray(), "texture.png" to byteArrayOf())
    }

    private fun zip(vararg entries: Pair<String, ByteArray>): ByteArray {
        val bytes = ByteArrayOutputStream()
        ZipOutputStream(bytes).use { zip ->
            for ((name, data) in entries) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(data)
                zip.closeEntry()
            }
        }
        return bytes.toByteArray()
    }
}
