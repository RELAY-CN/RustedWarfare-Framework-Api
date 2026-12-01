# Rusted Warfare Framework API

`api` 定义公共渲染契约 `RenderBackend` 和静态入口 `GameGL`。每个发行包在 `META-INF/services/kim.der.relaycn.rwframework.RenderBackend` 中登记一个后端。

- `api-pc-hook` 保存桌面 Game-Lib 和 Slick 的 ASM-F Mixin。启动、房间字体、音频、IME 和纹理生命周期交给 `DesktopBackend`，GL 调用转到公共接口。
- `render-patch-tools` 里的 `GameRenderCalls` 把桌面 GL 和 Android GLES20 的同签名静态调用转给 `GameGL`。新增桥接方法时，两端都从同一个类读取签名。
- `pc-patch-tools` 在构建时加载 ASM-F，注册 PC Mixin，检查原版 JAR 的 SHA-256 并组包。运行游戏无需携带补丁器。
- `api-pe-hook` 在构建时检查 Android 1.15-ZX APK 并改写 DEX 中同签名的 GLES20 调用。游戏保留原有 Activity、资源和上下文。

默认从 JitPack 解析固定提交的 ASM-F。本地联调时，先在 ASM-F 仓库执行 `gradle publishToMavenLocal -PreleaseVersion=local -PunsignedLocal`，再在这里运行 `gradle build publishToMavenLocal -PasmLocal`。两个游戏后端使用 `-PframeworkLocal` 消费这批本地制品。远端框架模块坐标为 `com.github.RELAY-CN.RustedWarfare-Framework-Api:<模块>:<提交版本>`。

桌面 1.15 的启动器和 Slick 渲染器从 Devil 修订 `1006c17` 的 Tiny 映射生成注入目标。使用原版宿主的后端沿用 `Display.sync`；实现 `AfterSwapFrameLimiter` 的后端可在交换缓冲区后限帧。

桌面后端需要定制 libRocket 菜单时，实现 `DesktopMenuBackend`，并在 `DesktopGameJar.build` 的变换回调中调用 `patchDesktopMenu`。焦点递归、附加绘制和设置页的注入只在此次组包中生效。
