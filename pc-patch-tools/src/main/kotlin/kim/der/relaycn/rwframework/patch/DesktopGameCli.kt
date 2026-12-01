package kim.der.relaycn.rwframework.patch

import java.nio.file.Path
import kim.der.relaycn.rwframework.desktop.DesktopTargets

/** 使用原版桌面宿主的后端只需提供其运行时 JAR。 */
object DesktopGameCli {
    @JvmStatic
    fun main(args: Array<String>) {
        require(args.size >= 3) { "Expected game directory, output JAR and backend libraries" }
        DesktopGameJar.build(Path.of(args[0]), Path.of(args[1]), args.drop(2).map { Path.of(it) },
            mainClass = DesktopTargets.DesktopLauncher.replace('/', '.'), metadata = listOf("ASM-Framework=0.0.2"))
    }
}
