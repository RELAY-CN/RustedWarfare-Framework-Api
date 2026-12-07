package kim.der.relaycn.rwframework.plugin

import java.net.URLClassLoader
import java.nio.file.Files
import java.nio.file.Path
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

class PluginDeclarationTest {
    @TempDir lateinit var directory: Path

    object Calls {
        val events = mutableListOf<String>()
        var unselectedInitializations = 0
        var invalidInitializations = 0
    }

    class Selected : BaseGamePlugin() {
        init { Calls.events.add("construct") }
        override val descriptor = PluginDescriptor("selected", "1")
        override fun load(context: PluginContext) { Calls.events.add("load") }
        override fun close() { Calls.events.add("close") }
    }

    class Unselected : BaseGamePlugin() {
        companion object { init { Calls.unselectedInitializations++ } }
        override val descriptor = PluginDescriptor("unselected", "1")
        override fun load(context: PluginContext) = error("Unselected plugin executed")
    }

    class WrongBase {
        companion object { init { Calls.invalidInitializations++ } }
    }

    class Failing : BaseGamePlugin() {
        init { error("Constructor failed") }
        override val descriptor = PluginDescriptor("failing", "1", requires = setOf("selected"))
        override fun load(context: PluginContext) = Unit
    }

    class Changing : BaseGamePlugin() {
        override var descriptor = PluginDescriptor("changing", "1")
        override fun load(context: PluginContext) {
            descriptor = PluginDescriptor("selected", "2", apiVersion = 99, requires = setOf("absent"))
        }
        override fun close() { Calls.events.add("close-changing") }
    }

    @BeforeEach fun resetEvents() { Calls.events.clear() }

    @Test
    @DisplayName("发现声明与选择加载均不初始化未选插件")
    fun discoversWithoutExecutingUnselectedPlugin() {
        val index = directory.resolve(PluginDeclaration.INDEX_RESOURCE)
        Files.createDirectories(index.parent)
        Files.write(index, Unselected::class.java.name.toByteArray(Charsets.UTF_8))
        val resource = directory.resolve("${PluginDeclaration.RESOURCE_PREFIX}${Unselected::class.java.name}.properties")
        Files.createDirectories(resource.parent)
        Files.write(resource, """
            id=unselected
            version=1
            apiVersion=1
            entryPoint=${Unselected::class.java.name}
        """.trimIndent().toByteArray(Charsets.UTF_8))
        URLClassLoader(arrayOf(directory.toUri().toURL()), javaClass.classLoader).use { loader ->
            val declarations = PluginDeclaration.discover(loader) + declaration("selected", Selected::class.java)
            PluginManager(PluginServices(emptyMap())).use { manager ->
                manager.loadDeclared(declarations, setOf("selected"), loader)
                assertEquals(listOf("selected"), manager.plugins().map { it.id })
                assertEquals(listOf("construct", "load"), Calls.events)
                assertEquals(0, Calls.unselectedInitializations)
            }
        }
        assertEquals(listOf("construct", "load", "close"), Calls.events)
    }

    @Test
    @DisplayName("整批基类验证失败时不执行任一构造器或静态初始化")
    fun rejectsWrongBaseBeforeConstructingBatch() {
        val declarations = listOf(declaration("selected", Selected::class.java), declaration("invalid", WrongBase::class.java))
        PluginManager(PluginServices(emptyMap())).use { manager ->
            assertThrows(IllegalArgumentException::class.java) {
                manager.loadDeclared(declarations, setOf("selected", "invalid"), javaClass.classLoader)
            }
            assertTrue(manager.plugins().isEmpty())
            assertTrue(Calls.events.isEmpty())
            assertEquals(0, Calls.invalidInitializations)
        }
    }

    @Test
    @DisplayName("依赖及 API 版本在构造之前校验")
    fun validatesDependenciesAndApiBeforeConstruction() {
        val valid = declaration("selected", Selected::class.java)
        val invalids = listOf(
            valid.copy(descriptor = valid.descriptor.copy(apiVersion = 2)),
            valid.copy(descriptor = valid.descriptor.copy(requires = setOf("missing"))),
        )
        invalids.forEach { declaration ->
            PluginManager(PluginServices(emptyMap())).use { manager ->
                assertThrows(RuntimeException::class.java) {
                    manager.loadDeclared(listOf(declaration), setOf("selected"), javaClass.classLoader)
                }
                assertTrue(Calls.events.isEmpty())
            }
        }
    }

    @Test
    @DisplayName("构造失败会按依赖顺序回滚已激活插件")
    fun rollsBackDependencyWhenConstructionFails() {
        val failure = declaration("failing", Failing::class.java).copy(
            descriptor = PluginDescriptor("failing", "1", requires = setOf("selected")),
        )
        PluginManager(PluginServices(emptyMap())).use { manager ->
            assertThrows(java.lang.reflect.InvocationTargetException::class.java) {
                manager.loadDeclared(listOf(failure, declaration("selected", Selected::class.java)),
                    setOf("failing"), javaClass.classLoader)
            }
            assertTrue(manager.plugins().isEmpty())
            assertEquals(listOf("construct", "load", "close"), Calls.events)
        }
    }

    @Test
    @DisplayName("伪造元数据或贡献时关闭实例并回滚注册")
    fun rejectsRuntimeDeclarationMismatch() {
        val valid = declaration("selected", Selected::class.java)
        for (invalid in listOf(valid.copy(descriptor = valid.descriptor.copy(version = "2")),
            valid.copy(uiIds = setOf("absent")))) {
            Calls.events.clear()
            PluginManager(PluginServices(emptyMap())).use { manager ->
                assertThrows(IllegalArgumentException::class.java) {
                    manager.loadDeclared(listOf(invalid), setOf("selected"), javaClass.classLoader)
                }
                assertTrue(manager.plugins().isEmpty())
                assertEquals("close", Calls.events.last())
            }
        }
    }

    @Test
    @DisplayName("加载期间改变声明时拒绝覆盖此前已加载插件")
    fun rejectsDescriptorChangesWithoutReplacingLoadedPlugin() {
        PluginManager(PluginServices(emptyMap())).use { manager ->
            manager.loadDeclared(listOf(declaration("selected", Selected::class.java)),
                setOf("selected"), javaClass.classLoader)
            assertThrows(IllegalArgumentException::class.java) {
                manager.loadDeclared(listOf(declaration("changing", Changing::class.java)),
                    setOf("changing"), javaClass.classLoader)
            }
            assertEquals(listOf(PluginDescriptor("selected", "1")), manager.plugins())
            assertEquals(listOf("construct", "load", "close-changing"), Calls.events)
        }
        assertEquals(listOf("construct", "load", "close-changing", "close"), Calls.events)
    }

    @Test
    @DisplayName("未知字段和重复贡献明确拒绝")
    fun rejectsMalformedDeclarations() {
        val base = "id=selected\nversion=1\napiVersion=1\nentryPoint=${Selected::class.java.name}\n"
        for (suffix in listOf("uiIds=one,one", "uiIds=one,", "unknown=true",
            "supportedPlatforms=linux-aarch64", "supportedPlatforms=linux-arm64,linux-arm64")) {
            assertThrows(IllegalArgumentException::class.java) {
                PluginDeclaration.read((base + suffix).byteInputStream())
            }
        }
    }

    @Test
    @DisplayName("区分平台无关插件和原生平台约束并归一化 JVM 架构名称")
    fun readsPlatformRestrictions() {
        val base = "id=selected\nversion=1\napiVersion=1\nentryPoint=${Selected::class.java.name}\n"
        val unrestricted = PluginDeclaration.read(base.byteInputStream())
        assertTrue(unrestricted.supportsPlatform("linux-arm64"))
        val restricted = PluginDeclaration.read((base + "supportedPlatforms=windows-x86,windows-x86_64").byteInputStream())
        assertTrue(restricted.supportsPlatform(PluginDeclaration.currentPlatform("Windows 11", "amd64")))
        assertTrue(restricted.supportsPlatform(PluginDeclaration.currentPlatform("Windows 10", "i386")))
        assertFalse(restricted.supportsPlatform(PluginDeclaration.currentPlatform("Linux", "aarch64")))
        assertFalse(restricted.supportsPlatform(PluginDeclaration.currentPlatform("Windows 11", "aarch64")))
        assertEquals("linux-arm64", PluginDeclaration.currentPlatform("Linux", "aarch64"))
        assertEquals("linux-riscv64", PluginDeclaration.currentPlatform("Linux", "riscv64"))
        assertEquals("android-arm64", PluginDeclaration.currentPlatform("Linux", "aarch64", "Dalvik"))
    }

    @Test
    @DisplayName("不兼容平台在预检与运行时构造插件之前拒绝")
    fun rejectsUnsupportedPlatformBeforeInitialization() {
        val unsupported = if (PluginDeclaration.currentPlatform() == "linux-arm64") "windows-x86" else "linux-arm64"
        val selected = declaration("selected", Selected::class.java).copy(
            uiIds = setOf("sample"), supportedPlatforms = setOf(unsupported))
        assertThrows(IllegalArgumentException::class.java) {
            PluginDeclaration.select(listOf(selected), "sample", null)
        }
        PluginManager(PluginServices(emptyMap())).use { manager ->
            assertThrows(IllegalArgumentException::class.java) {
                manager.loadDeclared(listOf(selected), setOf("selected"), javaClass.classLoader)
            }
        }
        assertTrue(Calls.events.isEmpty())
    }

    private fun declaration(id: String, type: Class<*>) = PluginDeclaration(PluginDescriptor(id, "1"), type.name)

    @Test
    @DisplayName("预检和运行时共用闭包并拒绝冲突、缺失、循环与不兼容 API")
    fun validatesSelectionBeforeLoading() {
        val dependency = declaration("dependency", Unselected::class.java)
        val selected = declaration("selected", Selected::class.java).copy(uiIds = setOf("sample"),
            descriptor = PluginDescriptor("selected", "1", requires = setOf("dependency")))
        assertEquals(listOf(dependency, selected), PluginDeclaration.select(listOf(selected, dependency), "sample", null))
        val invalids = listOf(listOf(selected),
            listOf(selected, dependency.copy(descriptor = dependency.descriptor.copy(requires = setOf("selected")))),
            listOf(selected, dependency.copy(descriptor = dependency.descriptor.copy(apiVersion = 2))),
            listOf(selected, dependency.copy(uiIds = setOf("sample"))))
        invalids.forEach { declarations ->
            assertThrows(RuntimeException::class.java) { PluginDeclaration.select(declarations, "sample", null) }
            PluginManager(PluginServices(emptyMap())).use { manager ->
                assertThrows(RuntimeException::class.java) {
                    manager.loadDeclared(declarations, setOf("selected"), javaClass.classLoader)
                }
            }
        }
        assertTrue(Calls.events.isEmpty())
    }

    @Test
    @DisplayName("声明扫描关闭归档句柄且替换后读取新版本")
    fun releasesArchiveAndReadsReplacement() {
        val archive = directory.resolve("plugin.apk")
        for (version in listOf("1", "2")) {
            java.util.jar.JarOutputStream(Files.newOutputStream(archive)).use { zip ->
                val resources = mapOf(PluginDeclaration.INDEX_RESOURCE to "sample.Plugin",
                    "${PluginDeclaration.RESOURCE_PREFIX}sample.Plugin.properties" to
                        "id=sample\nversion=$version\napiVersion=1\nentryPoint=sample.Plugin\n")
                resources.forEach { (name, value) ->
                    zip.putNextEntry(java.util.jar.JarEntry(name))
                    zip.write(value.toByteArray(Charsets.UTF_8)); zip.closeEntry()
                }
            }
            URLClassLoader(arrayOf(archive.toUri().toURL()), null).use {
                assertEquals(version, PluginDeclaration.discover(it).single().descriptor.version)
            }
            Files.delete(archive)
            assertFalse(Files.exists(archive))
        }
    }
}
