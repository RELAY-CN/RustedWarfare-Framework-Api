# Rusted Warfare Framework API

`api` 定义公共渲染契约 `RenderBackend` 和静态入口 `GameGL`。每个发行包在 `META-INF/services/kim.der.relaycn.rwframework.RenderBackend` 中登记一个后端。

- `api-pc-hook` 保存桌面 Game-Lib 和 Slick 的 ASM-F Mixin。启动、房间字体、音频、IME 和纹理生命周期交给 `DesktopBackend`，GL 调用转到公共接口。
- `pc-patch-tools` 在构建时加载 ASM-Framework 0.0.2，注册 PC Mixin，检查原版 JAR 的 SHA-256 并组包。运行游戏无需携带补丁器。
- `api-pe-hook` 在构建时检查 Android 1.15-ZX APK 并改写 DEX 中同签名的 GLES20 调用。游戏保留原有 Activity、资源和上下文。

运行 `./gradlew build publishToMavenLocal` 发布到本机，版本为 `local`。JitPack 坐标为 `com.github.RELAY-CN.RustedWarfare-Framework-Api:<模块>:<提交版本>`。
