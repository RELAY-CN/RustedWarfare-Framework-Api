package kim.der.relaycn.rwframework.patch

import java.nio.file.Path
import kim.der.relaycn.rwframework.desktop.DesktopTargets

/** 使用原版桌面宿主的后端只需提供其运行时 JAR。 */
object DesktopGameCli {
    /**
     * 构建仍使用原版桌面启动器的后端运行时 JAR。
     *
     * @param args 依次为原版目录、输出 JAR、一个或多个后端依赖 JAR
     * @throws IllegalArgumentException 参数少于三个或路径参数无效
     * @throws IllegalStateException 原版输入或补丁校验失败
     * @throws java.io.IOException 读取输入或写出产物失败
     * @see DesktopGameJar.build
     */
    @JvmStatic
    fun main(args: Array<String>) {
        require(args.size >= 3) { "Expected game directory, output JAR and backend libraries" }
        DesktopGameJar.build(Path.of(args[0]), Path.of(args[1]), args.drop(2).map { Path.of(it) },
            mainClass = DesktopTargets.DesktopLauncher.replace('/', '.'))
    }
}
