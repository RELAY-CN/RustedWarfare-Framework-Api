# Rusted Warfare Framework API

`render-api` 定义游戏 OpenGL 调用与渲染后端之间的接口。桌面 1.15 的 Game-Lib 和 Slick 可以通过 `desktop-patcher` 重定向已支持的静态调用。后端实现 `RenderBackend`，在 `META-INF/services/kim.der.relaycn.rwframework.RenderBackend` 中登记实现类。一个发行包放一个实现。

在 JDK 17 或更高版本上运行 `./gradlew build publishToMavenLocal`，本机版本为 `local`。两个模块使用 Maven 组 `com.github.RELAY-CN.RustedWarfare-Framework-Api`。远端构建通过 JitPack 取指定修订版本。

桌面补丁器接受原版目录、输出 JAR、后端依赖和平台专用变换，检查 1.15 输入的 SHA-256，逐类生成补丁记录。原版玩法和网络类发生变化时，打包会失败。运行时接口只依赖 Kotlin 标准库。
