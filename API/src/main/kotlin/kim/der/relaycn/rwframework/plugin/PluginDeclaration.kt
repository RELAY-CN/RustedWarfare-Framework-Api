package kim.der.relaycn.rwframework.plugin

import java.io.InputStream
import java.util.Properties

/**
 * 可在执行插件代码前读取的声明；UI 与协议 ID 必须和 load 实际注册的贡献完全一致。
 *
 * @property descriptor 插件身份、契约版本和依赖
 * @property entryPoint 包含包名的 JVM 入口类名，允许嵌套类的美元符号
 * @property uiIds 加载时将注册的 UI ID，必须以小写字母开头且至多 96 位
 * @property protocolIds 加载时将注册的协议 ID，格式与 UI ID 相同
 * @property supportedPlatforms 支持的系统与架构组合，空集合表示不限制平台
 * @throws IllegalArgumentException 入口类名、贡献 ID 或平台标识格式无效
 */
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

    /**
     * 判断声明是否允许在指定平台运行，不加载插件或探测原生库。
     *
     * @param platform 已归一化的平台标识，默认由 [currentPlatform] 获取
     * @return 未限制平台或标识位于支持集合时为 true
     */
    fun supportsPlatform(platform: String = currentPlatform()): Boolean =
        supportedPlatforms.isEmpty() || platform in supportedPlatforms

    /**
     * 插件声明的资源约定、解析及依赖预检入口。
     */
    companion object {
        /**
         * 逐行列出入口类名的 UTF-8 索引资源路径，支持井号行内注释。
         */
        const val INDEX_RESOURCE = "META-INF/services/kim.der.relaycn.rwframework.plugin.GamePlugin"
        /**
         * 声明资源目录；后接入口全限定类名与 `.properties` 扩展名。
         */
        const val RESOURCE_PREFIX = "META-INF/rw-plugins/"

        /**
         * 归一化 JVM 的系统与架构名称，Dalvik 虚拟机优先识别为 Android。
         *
         * 未知系统和架构保留转为小写的输入，避免误认为已支持的平台。
         *
         * @param osName JVM 系统名称，默认读取 os.name
         * @param architecture JVM 架构名称，默认读取 os.arch
         * @param vmName 虚拟机名称，默认读取 java.vm.name
         * @return 以连字符连接的系统与架构，如 windows-x86_64
         */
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

        /**
         * 校验整个候选目录的 API、身份和贡献唯一性，不执行插件代码。
         *
         * 此步骤不检查依赖闭包与平台兼容性；UI ID 与协议 ID 分别检查唯一性。
         *
         * @param declarations 待校验的全部候选声明
         * @throws IllegalArgumentException API 版本不是 1，或插件 ID、入口、同类贡献 ID 重复
         */
        fun validate(declarations: Collection<PluginDeclaration>) {
            require(declarations.all { it.descriptor.apiVersion == 1 }) { "Unsupported plugin API" }
            listOf(declarations.map { it.descriptor.id }, declarations.map { it.entryPoint },
                declarations.flatMap { it.uiIds }, declarations.flatMap { it.protocolIds }).forEach { ids ->
                require(ids.distinct().size == ids.size) { "Duplicate plugin declaration or contribution" }
            }
        }

        /**
         * 选择提供目标界面和协议的插件，并返回其依赖闭包。
         *
         * @param declarations 待选择的全部候选声明，整个集合先接受 [validate] 校验
         * @param ui 目标 UI ID
         * @param protocol 目标协议 ID；null 表示协议由宿主提供
         * @return 去重且依赖先于使用方的声明列表
         * @throws IllegalArgumentException 候选校验失败或选中插件不支持当前平台
         * @throws IllegalStateException 目标贡献或依赖缺失，或依赖存在循环
         */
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

        /**
         * 展开所选插件的依赖，供预检与运行时加载共用。
         *
         * [availableIds] 中的插件视为已满足，不再检查其依赖或平台，也不重复返回。
         *
         * @param declarations 本次候选目录，整个集合先接受 [validate] 校验
         * @param selectedIds 需要加载的根插件 ID
         * @param availableIds 宿主已加载并验证的插件 ID
         * @return 依赖优先、每个插件至多出现一次的待加载声明
         * @throws IllegalArgumentException 候选校验失败或待加载插件不支持当前平台
         * @throws IllegalStateException 所选插件或其依赖缺失，或依赖存在循环
         */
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

        /**
         * 读取 UTF-8 Properties 声明，不加载入口类；输入流由调用者关闭。
         *
         * 省略或空白的可选列表表示空集合，非空列表拒绝空项与重复项。
         * API 数字在此解析，版本支持性留给 [validate] 检查。
         *
         * @param input 位于声明起点的输入流
         * @return 通过字段格式检查的声明
         * @throws IllegalArgumentException 未知或缺失必填字段、数值或声明格式无效
         * @throws java.io.IOException 读取声明失败
         */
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

        /**
         * 枚举加载器可见的声明资源，不实例化插件或执行其静态初始化。
         *
         * 相同索引入口去重，每个入口必须恰好对应一份声明。自开的输入流均会关闭，
         * URL 连接禁用缓存，避免持有已替换的归档；加载器仍由调用者管理。
         *
         * @param loader 能访问插件索引及声明资源的类加载器
         * @return 按发现顺序读取的声明；身份冲突和依赖关系仍需后续校验
         * @throws IllegalArgumentException 入口或声明无效、声明资源缺失或重复、入口不一致
         * @throws java.io.IOException 枚举或读取资源失败
         */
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
