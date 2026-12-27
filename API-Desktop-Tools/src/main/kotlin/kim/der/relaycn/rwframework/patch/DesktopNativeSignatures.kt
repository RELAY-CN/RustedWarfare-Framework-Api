package kim.der.relaycn.rwframework.patch

import org.objectweb.asm.ClassReader
import org.objectweb.asm.ClassWriter
import java.nio.file.Files
import java.nio.file.Path
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/** 从桌面运行归档生成编译器使用的类签名。输出没有方法体，只能放入编译类路径。 */
object DesktopNativeSignatures {
    /** 参数依次为包含原生 JAR 的 ZIP 和签名 JAR 输出路径。 */
    @JvmStatic fun main(args: Array<String>) {
        require(args.size == 2) { "Expected desktop archive and signature JAR" }
        generate(Path.of(args[0]), Path.of(args[1]))
    }

    /**
     * 按归档顺序读取类，后置 JAR 中的同名类覆盖先前定义，与房间加载游戏自带 Android 类型的顺序一致。
     * 保留字段常量、注解和泛型，重新建立常量池，避免方法实现引用进入签名。
     *
     * @throws IllegalArgumentException 输入没有类、类名与条目路径不匹配或输出与输入为同一文件
     * @throws java.io.IOException 归档读取或写入失败
     */
    fun generate(archive: Path, output: Path) {
        require(!Files.exists(output) || !Files.isSameFile(archive, output)) { "Cannot overwrite the desktop archive" }
        val signatures = sortedMapOf<String, ByteArray>()
        ZipFile(archive.toFile()).use { zip ->
            for (library in zip.entries().asSequence().filter { it.name.endsWith(".jar") }) {
                ZipInputStream(zip.getInputStream(library)).use { jar ->
                    while (true) {
                        val name = jar.nextEntry?.name?.removePrefix("/") ?: break
                        if (!name.endsWith(".class") || name == "module-info.class" || name.startsWith("META-INF/")) continue
                        val reader = ClassReader(jar.readBytes())
                        require(name == "${reader.className}.class") { "Invalid class entry ${library.name}/$name" }
                        val writer = ClassWriter(0)
                        reader.accept(writer, ClassReader.SKIP_CODE or ClassReader.SKIP_DEBUG or ClassReader.SKIP_FRAMES)
                        signatures[name] = writer.toByteArray()
                    }
                }
            }
        }
        require(signatures.isNotEmpty()) { "No desktop classes in $archive" }
        Files.createDirectories(output.toAbsolutePath().parent)
        ZipOutputStream(Files.newOutputStream(output)).use { jar ->
            for ((name, bytes) in signatures) {
                jar.putNextEntry(ZipEntry(name).apply { time = 0 })
                jar.write(bytes)
                jar.closeEntry()
            }
        }
    }
}
