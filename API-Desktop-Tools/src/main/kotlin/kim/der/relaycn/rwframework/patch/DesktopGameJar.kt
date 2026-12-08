package kim.der.relaycn.rwframework.patch

import java.net.URLClassLoader
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption.REPLACE_EXISTING
import java.security.MessageDigest
import java.util.HexFormat
import java.util.jar.JarEntry
import java.util.jar.JarFile
import java.util.jar.JarOutputStream

/**
 * 校验原版桌面输入、应用变换并组合宿主运行时 JAR 的构建入口。
 */
object DesktopGameJar {
    private const val ORIGINAL_SHA256 = "8a550a37e2d8a5430866090d4e7d5892f9010b47f52a5a09350fc66c620deec9"
    /**
     * 校验固定版本 game-lib.jar 后组合原版库、后端依赖及类目录，输出补丁记录。
     *
     * 输出必须位于原版目录之外。先写临时 JAR 再替换目标，随后写同目录 patches.txt；
     * 因此报告写入失败时目标 JAR 可能已经更新。所有自行打开的流和临时类加载器均会关闭。
     * 平台条目先于原版条目加入；依赖按顺序覆盖已有同名项，服务索引合并去重，类目录最后覆盖。
     *
     * @param originalDir 含固定摘要 game-lib.jar 及 libs 目录的原版目录
     * @param destination 目标 JAR 路径，已存在的目标会被替换
     * @param dependencies 按合并顺序排列的运行时依赖 JAR
     * @param classDirectories 最后覆盖的类和资源目录，不存在或非目录的项跳过
     * @param replacedLibraries 按文件名排除的原版 JAR 集合
     * @param metadata 追加到补丁报告的文本行
     * @param mainClass Manifest 主类；null 表示不生成入口 Manifest
     * @param applyCompatibilityPatches 是否应用旧宿主 Hook 与绘图调用兼容补丁
     * @param platformEntries 原版读取前向条目表填入平台资源的回调
     * @param transform 对每个保留原版 class 执行的附加变换，接收内部类名、兼容补丁后的字节及临时层级加载器
     * @throws IllegalArgumentException 输出位于原版目录或缺少 ASM 版本资源
     * @throws IllegalStateException 原版摘要不匹配、预期变换未命中，或原版 class 变换修改了游戏/网络受保护包
     * @throws java.io.IOException 读取、组包、替换目标或写补丁报告失败
     */
    fun build(
        originalDir: Path,
        destination: Path,
        dependencies: List<Path>,
        classDirectories: List<Path> = emptyList(),
        replacedLibraries: Set<String> = emptySet(),
        metadata: List<String> = emptyList(),
        mainClass: String? = null,
        applyCompatibilityPatches: Boolean = true,
        platformEntries: (MutableMap<String, ByteArray>) -> Unit = {},
        transform: (String, ByteArray, ClassLoader) -> ByteArray = { _, bytes, _ -> bytes },
    ) {
        val original = originalDir.toRealPath()
        val output = destination.toAbsolutePath().normalize()
        val existingParent = generateSequence(output.parent) { it.parent }.first { Files.exists(it) }.toRealPath()
        require(!output.startsWith(original) && !existingParent.startsWith(original)) {
            "Output cannot be in original directory"
        }
        Files.createDirectories(output.parent)
        require(!output.parent.toRealPath().startsWith(original)) { "Output cannot be in original directory" }
        val originalJar = original.resolve("game-lib.jar")
        val hash = Files.newInputStream(originalJar).use { input ->
            val digest = MessageDigest.getInstance("SHA-256")
            val buffer = ByteArray(65536)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) {
                    break
                }
                digest.update(buffer, 0, count)
            }
            HexFormat.of().formatHex(digest.digest())
        }
        check(hash == ORIGINAL_SHA256) { "Unsupported original game-lib.jar SHA-256: $hash" }
        val entries = sortedMapOf<String, ByteArray>()
        platformEntries(entries)
        val report = mutableListOf<String>()
        val originals = listOf(originalJar) + Files.list(original.resolve("libs")).use { paths ->
            paths.filter { it.toString().endsWith(".jar") }.sorted().toList()
        }
        val gameTransform = if (applyCompatibilityPatches) DesktopGameTransform() else null
        URLClassLoader(originals.map { it.toUri().toURL() }.toTypedArray(), javaClass.classLoader).use { hierarchy ->
            for (path in originals) {
                if (path.fileName.toString() in replacedLibraries) {
                    continue
                }
                JarFile(path.toFile()).use { jar ->
                    for (entry in jar.entries().asSequence()) {
                        if (entry.isDirectory || skip(entry.name)) {
                            continue
                        }
                        val bytes = jar.getInputStream(entry).use { it.readAllBytes() }
                        val result = if (entry.name.endsWith(".class")) {
                            val type = entry.name.removeSuffix(".class")
                            val transformed = gameTransform?.apply(type, bytes, hierarchy) ?: bytes
                            val patched = transform(type, transformed, hierarchy)
                            if (!bytes.contentEquals(patched)) {
                                check(
                                    !type.startsWith("com/corrodinggames/rts/game/") &&
                                        !type.startsWith("com/corrodinggames/rts/gameFramework/j/"),
                                ) {
                                    "Forbidden gameplay/network change: $type"
                                }
                                report.add("PATCH ${entry.name}")
                            }
                            patched
                        } else {
                            bytes
                        }
                        entries.putIfAbsent(entryName(path, entry.name), result)
                    }
                }
            }
        }
        for (path in dependencies) {
            JarFile(path.toFile()).use { jar ->
                for (entry in jar.entries().asSequence()) {
                    if (!entry.isDirectory && !skip(entry.name)) {
                        val bytes = jar.getInputStream(entry).use { it.readAllBytes() }
                        val name = entryName(path, entry.name)
                        if (name.startsWith("META-INF/services/") && name in entries) {
                            val existing = entries.getValue(name).decodeToString().lineSequence()
                            val added = bytes.decodeToString().lineSequence()
                            entries[name] = (existing + added)
                                .filter { it.isNotBlank() }
                                .distinct()
                                .joinToString("\n", postfix = "\n")
                                .encodeToByteArray()
                        } else {
                            entries[name] = bytes
                        }
                    }
                }
            }
        }
        for (root in classDirectories) {
            if (!Files.isDirectory(root)) {
                continue
            }
            Files.walk(root).use { paths ->
                for (path in paths.filter { Files.isRegularFile(it) }.sorted().toList()) {
                    entries[root.relativize(path).toString().replace('\\', '/')] = Files.readAllBytes(path)
                }
            }
        }
        val patchedCount = report.size
        val asmRevision = requireNotNull(kim.der.relaycn.asm.AsmRegistry::class.java
            .getResourceAsStream("/gradleRes/ASM-Framework/GitCommitHash.txt")).bufferedReader().use { it.readText().trim() }
        report.add("ASM-Framework=$asmRevision")
        report.addAll(metadata)
        report.add("original.sha256=$hash")
        entries["META-INF/rw-patches.txt"] = report.joinToString("\n").toByteArray()
        if (mainClass != null) {
            entries["META-INF/MANIFEST.MF"] = "Manifest-Version: 1.0\r\nMain-Class: $mainClass\r\n\r\n".encodeToByteArray()
        }
        val temporary = Files.createTempFile(output.parent, "game-runtime-", ".tmp")
        try {
            JarOutputStream(Files.newOutputStream(temporary)).use { jar ->
                for ((name, bytes) in entries) {
                    jar.putNextEntry(JarEntry(name).apply { time = 0 })
                    jar.write(bytes)
                    jar.closeEntry()
                }
            }
            Files.move(temporary, output, REPLACE_EXISTING)
        } finally {
            Files.deleteIfExists(temporary)
        }
        Files.write(output.resolveSibling("patches.txt"), report)
        println("Patched runtime: $output; ${entries.size} entries, $patchedCount patched classes")
    }

    // 不同依赖常有同名的 LICENSE 或 NOTICE，按来源分目录存放。
    private fun entryName(jar: Path, name: String): String = if (name.substringAfterLast('/').uppercase().let {
            it.startsWith("LICENSE") || it.startsWith("NOTICE") ||
                it.startsWith("COPYING")
        }
    ) {
        "META-INF/licenses/${jar.fileName}/$name"
    } else {
        name
    }

    private fun skip(name: String): Boolean =
        name.startsWith("java/") || name.startsWith("javax/") || name.startsWith("sun/") ||
            name == "META-INF/MANIFEST.MF" || name == "META-INF/INDEX.LIST" || name.endsWith("module-info.class") ||
            Regex("META-INF/[^/]+\\.(SF|RSA|DSA)").matches(name)
}
