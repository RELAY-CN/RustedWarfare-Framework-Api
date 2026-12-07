package kim.der.relaycn.rwframework.plugin

import java.io.InputStream
import java.util.Properties

/** 可在执行插件代码前读取的声明；UI 与协议 ID 必须和 load 实际注册的贡献完全一致。 */
data class PluginDeclaration(
    val descriptor: PluginDescriptor,
    val entryPoint: String,
    val uiIds: Set<String> = emptySet(),
    val protocolIds: Set<String> = emptySet(),
    val supportedPlatforms: Set<String> = emptySet(),
) {
    init {
        require(entryPoint.matches(Regex("[A-Za-z_$][A-Za-z0-9_$]*(\\.[A-Za-z_$][A-Za-z0-9_$]*)+"))) {
            "Invalid plugin entry point: $entryPoint"
        }
        require((uiIds + protocolIds).all { it.matches(Regex("[a-z][a-z0-9.-]{0,95}")) }) {
            "Invalid plugin contribution ID: ${descriptor.id}"
        }
        require(supportedPlatforms.all { it.matches(Regex("(windows|linux|macos|android)-(x86|x86_64|arm|arm64)")) }) {
            "Invalid supportedPlatforms: ${descriptor.id}"
        }
    }

    /** 空集合表示平台无关；受限插件只允许声明列出的系统与 CPU 架构。 */
    fun supportsPlatform(platform: String = currentPlatform()): Boolean =
        supportedPlatforms.isEmpty() || platform in supportedPlatforms

    companion object {
        const val INDEX_RESOURCE = "META-INF/services/kim.der.relaycn.rwframework.plugin.GamePlugin"
        const val RESOURCE_PREFIX = "META-INF/rw-plugins/"

        /** 归一化 JVM 平台名称；未知架构保留原值，不能误当作已支持的架构。 */
        fun currentPlatform(osName: String = System.getProperty("os.name"),
            architecture: String = System.getProperty("os.arch"),
            vmName: String = System.getProperty("java.vm.name")): String {
            val os = when {
                vmName.equals("Dalvik", true) -> "android"
                osName.startsWith("Windows", true) -> "windows"
                osName.equals("Linux", true) -> "linux"
                osName.equals("Mac OS X", true) || osName.equals("Darwin", true) -> "macos"
                else -> osName.lowercase(java.util.Locale.ROOT)
            }
            val arch = when (val value = architecture.lowercase(java.util.Locale.ROOT)) {
                "amd64", "x86_64", "x64" -> "x86_64"
                "x86", "i386", "i486", "i586", "i686" -> "x86"
                "aarch64", "arm64", "armv8" -> "arm64"
                "arm", "arm32", "armv7", "armv7l" -> "arm"
                else -> value
            }
            return "$os-$arch"
        }

        /** 校验整个候选目录的 API、身份和贡献唯一性；不会执行插件代码。 */
        fun validate(declarations: Collection<PluginDeclaration>) {
            require(declarations.all { it.descriptor.apiVersion == 1 }) { "Unsupported plugin API" }
            listOf(declarations.map { it.descriptor.id }, declarations.map { it.entryPoint },
                declarations.flatMap { it.uiIds }, declarations.flatMap { it.protocolIds }).forEach { ids ->
                require(ids.distinct().size == ids.size) { "Duplicate plugin declaration or contribution" }
            }
        }

        /** 根据界面及可选协议返回依赖优先的声明；null 协议表示宿主自行提供协议。 */
        fun select(declarations: Collection<PluginDeclaration>, ui: String, protocol: String?): List<PluginDeclaration> {
            validate(declarations)
            val ids = linkedSetOf(checkNotNull(declarations.singleOrNull { ui in it.uiIds }) {
                "Missing UI plugin: $ui"
            }.descriptor.id)
            if (protocol != null) ids.add(checkNotNull(declarations.singleOrNull { protocol in it.protocolIds }) {
                "Missing protocol plugin: $protocol"
            }.descriptor.id)
            return dependencyOrder(declarations, ids)
        }

        /** 预检和运行时共用依赖闭包；已加载的依赖无需重复出现在本次候选目录。 */
        fun dependencyOrder(declarations: Collection<PluginDeclaration>, selectedIds: Set<String>,
            availableIds: Set<String> = emptySet()): List<PluginDeclaration> {
            validate(declarations)
            val catalog = declarations.associateBy { it.descriptor.id }
            val selected = linkedMapOf<String, PluginDeclaration>()
            val visiting = mutableSetOf<String>()
            fun include(id: String) {
                if (id in availableIds || id in selected) return
                check(visiting.add(id)) { "Cyclic plugin dependency: $id" }
                val declaration = checkNotNull(catalog[id]) { "Missing plugin declaration: $id" }
                require(declaration.supportsPlatform()) {
                    "Plugin $id does not support ${currentPlatform()}; supported: ${declaration.supportedPlatforms.joinToString()}"
                }
                declaration.descriptor.requires.forEach(::include)
                visiting.remove(id)
                selected[id] = declaration
            }
            selectedIds.forEach(::include)
            return selected.values.toList()
        }

        /** 读取 UTF-8 声明，不加载入口类；输入流由调用者关闭。 */
        fun read(input: InputStream): PluginDeclaration {
            val values = Properties().apply { load(input.reader(Charsets.UTF_8)) }
            val supported = setOf("id", "version", "apiVersion", "requires", "entryPoint", "uiIds", "protocolIds", "supportedPlatforms")
            require(values.stringPropertyNames().all { it in supported }) { "Unknown plugin declaration field" }
            fun required(name: String) = requireNotNull(values.getProperty(name)?.trim()?.takeIf { it.isNotEmpty() }) {
                "Missing plugin declaration field: $name"
            }
            fun ids(name: String): Set<String> {
                val value = values.getProperty(name)?.trim().orEmpty()
                if (value.isEmpty()) return emptySet()
                val parts = value.split(',').map(String::trim)
                require(parts.none(String::isEmpty) && parts.size == parts.toSet().size) { "Invalid $name: $value" }
                return parts.toSet()
            }
            return PluginDeclaration(
                PluginDescriptor(required("id"), required("version"), required("apiVersion").toInt(), ids("requires")),
                required("entryPoint"), ids("uiIds"), ids("protocolIds"), ids("supportedPlatforms"),
            )
        }

        /** 枚举 JAR/APK 的声明资源，不实例化服务提供者或执行静态初始化。 */
        fun discover(loader: ClassLoader): List<PluginDeclaration> {
            val entries = loader.getResources(INDEX_RESOURCE).toList().flatMap { url ->
                // 归档可能刚被替换；禁用 URL 全局 JAR 缓存，关闭输入后不得继续占用旧文件。
                url.openConnection().apply { useCaches = false }.getInputStream().bufferedReader(Charsets.UTF_8).use { input ->
                    input.readLines().map { it.substringBefore('#').trim() }.filter(String::isNotEmpty)
                }
            }.distinct()
            return entries.map { entry ->
                require(entry.matches(Regex("[A-Za-z_$][A-Za-z0-9_$]*(\\.[A-Za-z_$][A-Za-z0-9_$]*)+"))) {
                    "Invalid plugin index entry: $entry"
                }
                val resources = loader.getResources("$RESOURCE_PREFIX$entry.properties").toList()
                require(resources.size == 1) { "Expected one declaration for $entry, found ${resources.size}" }
                resources.single().openConnection().apply { useCaches = false }.getInputStream().use(::read).also {
                    require(it.entryPoint == entry) { "Plugin index and declaration disagree: $entry" }
                }
            }
        }
    }
}
