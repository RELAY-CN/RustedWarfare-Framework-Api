package kim.der.relaycn.rwframework.patch

import java.nio.file.Path

/** 完整宿主直接实现引擎接口，无需注入旧窗口、Slick 或 libRocket 的兼容补丁。 */
object HostedGameCli {
    /**
     * 构建由指定宿主主类启动的运行时，排除旧窗口库并关闭原桌面兼容补丁。
     *
     * @param args 依次为原版目录、输出 JAR、宿主主类、一个或多个运行时 JAR
     * @throws IllegalArgumentException 参数少于四个或路径参数无效
     * @throws IllegalStateException 原版输入校验失败
     * @throws java.io.IOException 读取输入或写出产物失败
     * @see DesktopGameJar.build
     */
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
