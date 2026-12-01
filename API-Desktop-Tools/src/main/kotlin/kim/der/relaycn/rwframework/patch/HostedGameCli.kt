package kim.der.relaycn.rwframework.patch

import java.nio.file.Path

/** 完整宿主直接实现引擎接口，无需注入旧窗口、Slick 或 libRocket 的兼容补丁。 */
object HostedGameCli {
    @JvmStatic fun main(args: Array<String>) {
        require(args.size >= 4) { "Expected original directory, output JAR, main class and runtime JARs" }
        DesktopGameJar.build(
            Path.of(args[0]), Path.of(args[1]), args.drop(3).map { Path.of(it) },
            replacedLibraries = setOf("lwjgl.jar", "lwjgl_util.jar", "lwjgl_util_applet.jar", "jinput.jar", "slick.jar", "natives-linux.jar"),
            mainClass = args[2], applyCompatibilityPatches = false,
            metadata = listOf("host=${args[2]}", "legacy.compatibility=false")
        )
    }
}
