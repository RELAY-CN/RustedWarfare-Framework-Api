# 模块与后端接入

[返回 README](../README.md) · [可替换 UI](ui.md)

## 公共边界

`API` 提供 `RenderBackend` 和静态入口 `GameGL` 来转发绘图调用。`kim.der.relaycn.rwframework.ui` 中的 `GameClient`、`GameUi`、`UiHost` 和 `GameUiController` 提供 UI 替换所需的业务和宿主接口。

`RustedWarfare-For-libGDX` 的桌面和 Android 宿主使用这些接口以及插件契约，并接入各自的平台模块。RW-HPS (IronCore) 使用同一模块中的[共享帧回调](#rw-hps-ironcore)。

使用 `GameGL` 的发行包在 `META-INF/services/kim.der.relaycn.rwframework.RenderBackend` 中登记**恰好一个**后端实现。`GameGL` 通过 `ServiceLoader.single()` 加载，缺失或重复都会失败。

## 构建期补丁与旧宿主兼容

- `API-Desktop-Hook` 保存桌面 Game-Lib 和 Slick 的 ASM-Framework Mixin。启动、房间字体、音频、IME 和纹理生命周期交给 `DesktopBackend`，GL 调用转到公共接口。这条路径适用于旧桌面宿主。
- `API-Render-Tools` 的 `GameRenderCalls` 把桌面 GL 和 Android GLES20 的同签名静态调用转给 `GameGL`。两端从同一个桥接类读取签名。
- `API-Desktop-Tools` 在构建时加载 ASM-Framework，注册 PC Mixin，检查原版 JAR 的 SHA-256 并组包，也为 Headless 适配提供原生类编译签名。运行游戏无需携带补丁器；不匹配的原版 JAR 会被拒绝。
- `API-Mobile-Hook` 检查 Android 1.15 APK，提取并改写其中 `classes.dex` 的 GLES20 调用，输出新的 DEX。它本身不替换 Activity，也不完成 APK 重打包与签名。

libGDX Android 宿主使用同模块的 [`HostedAndroidApk`](../API-Mobile-Hook/src/main/kotlin/kim/der/relaycn/rwframework/pe/HostedAndroidApk.kt) 替换安装包名、启动 Activity 和 FileProvider authority，同时展开原版相对组件名。CLI 的三个参数依次为原 APK、输出目录和应用 ID；启动类固定为 `kim.der.relaycn.rwgdx.host.RwGdxActivity`，不能仅靠这些参数改成任意宿主。分享方法中的 authority 一并改写，避免包名改变后无法分享文件。组包示例见 [libGDX Android 构建文档](https://github.com/RELAY-CN/RustedWarfare-For-libGDX/blob/main/docs/build.md#android)。

合并官方 Android AAR 资源时，先用 aapt2 生成应用资源，再调用 `AndroidResourceTable`，传入原 APK、链接后的 APK 和输出 `resources.arsc` 路径。工具保留原全局字符串池与附加翻译包，将新应用包的字符串引用重定位到追加的字符串区。组包时使用该资源表和链接 APK 的 `res/`，不要直接使用 aapt2 丢弃附加包后的资源表。不支持的资源编码会终止构建。

桌面 1.15 的启动器、Slick 渲染器与游戏容器、公共 libRocket 注入目标由 Devil 的 Tiny 映射生成，修订固定在 [Hook 构建配置](../API-Desktop-Hook/build.gradle)。使用原版宿主的后端沿用 `Display.sync`；实现 `AfterSwapFrameLimiter` 的后端可在交换缓冲区后限帧。

分享方法 authority 改写与 `AndroidResourceTable` 从 Framework 提交 `f469f26` 起提供。libGDX 的 Kotlin DSL 构建版本 `882c25f` 默认依赖 `c0e312005e`，Android 的 `patchGame` 调用 `HostedAndroidApk`，`assembleUnsigned` 依赖 `preserveTranslationResources`，最终写入合并后的 `resources.arsc`。自定义组包仍需显式安排资源表处理；单独调用 `HostedAndroidApk` 不会完成这一步。

历史版本 `5aa0eeb` 的 libGDX 默认依赖 `8ce4591`，当时直接复制原 DEX，且未接入资源表工具。维护该旧版本时，需要同时升级 Framework 依赖和 Android 资源任务，不能只照搬当前组包命令。

已有旧桌面后端需要定制 libRocket 菜单时，可实现 `DesktopMenuBackend`，并在 `DesktopGameJar.build` 的变换回调中调用 `patchDesktopMenu`。焦点递归、附加绘制和设置页的注入只在此次组包中生效。这是兼容旧后端的路径；新的 libGDX 宿主采用下节的 `GameUi` 边界，不调用旧菜单。

## 新 libGDX 宿主与 UI

libGDX 承担桌面的窗口、Android 的 Activity，以及绘制、输入和生命周期。宿主实现 `GameClient` 连接原版业务，实现 `UiHost` 提供渲染线程调度和文本输入，再用 `GameUiController` 管理展示层。

桌面和 Android 宿主默认选择 `rmlui`。两端还支持 `material`、`hig` 和 `fluent`，桌面可在支持原生库的平台选择 `librocket`。宿主依据 `rw.ui` 选择界面，Android 优先读取同名 Intent 字符串参数。`GdxPlugins` 通过 `PluginDeclaration.discover` 读取入口索引和声明，再由 `loadDeclared` 校验并加载所选界面、协议及其依赖；未选插件不提前实例化。旧 `GameUiFactory` 服务索引需要迁移为插件入口及声明，格式见[插件发现与装载](plugins.md#发现与装载)。

协议通过 `rw.protocol` 显式选择，省略或指定 `legacy` 时直接使用平台 `GameClient`，无需协议插件声明。宿主从声明中查找选定的协议。缺少界面插件时，用户可在启动页安装或选择插件。显式指定的协议不可用时，宿主报告错误。

宿主将平台 `GameClient` 或选定的 `GameProtocol` 包装为 `PluginGameClient`，再传给 `GameUiController`。UI 向该客户端提交命令；Controller 读取初始快照，并通过 `UiHost.post` 投递后续快照和事件。Controller 本身不读取系统属性，也不选择工厂或协议。

[RmlUi](https://github.com/mikke89/RmlUi) 后端通过 JNI 加载原生库，由 libGDX 执行绘制。原生源码位于 libGDX 项目的 `RmlUi/Native`。桌面构建覆盖 Windows x86/x64、Linux x64/ARM32/ARM64、macOS x64/ARM64。完整示例见 [UI 接入教程](ui.md)。

## RW-HPS (IronCore)

`Game-Headless` 和 `Server-Core` 通过 `API` 的 `GameFrameListener` 接收帧前、帧后回调。与桌面和 Android 的 `GameProtocol` 一样，宿主在游戏帧线程同步调用，步长以秒为单位。libGDX 宿主在 UI 绘制前派发 `afterFrame`，无头宿主在游戏更新结束后派发。

`GameRenderer` 由宿主在引擎初始化前选定。桌面和 Android 使用 `GameRenderer.WithBackend`，具体实现为 `GameGL`。HPS 的空画布实现 `GameRenderer.Disabled`，不提供图形后端，跳过窗口、上下文、纹理及每帧绘制。需要截图的房间可在 CPU 上保留像素，独立于平台渲染服务。

`Game-Headless` 在构建时调用 `API-Desktop-Tools` 的 `HeadlessGameArchive`，从原版 `libs.zip` 移除 Slick、LWJGL 及依赖它们的桌面类。运行包内的 `kim/der/relaycn/headless/libs.zip` 和 `DesktopNativeSignatures` 的输入共用这一裁剪结果。`compileOnlyApi` 将签名提供给同仓的 `Server-Core` 编译，发布元数据只传递共享 `API` 和引擎所需的运行依赖。

每个 JVM 房间使用独立加载器，从引擎 JAR 内的同一份 `libs.zip` 读取原始类并应用 Mixin。房间生命周期、玩家、单位和脚本接口由 HPS 提供，游戏原生类型由房间加载器定义。

## 本地联调与版本

默认 ASM-Framework 依赖固定为 JitPack 提交 `7ccece8be8`。框架默认版本为 `local`；模块目录、Gradle 路径和本地 Maven artifactId 使用 `API`、`API-Desktop-Hook`、`API-Mobile-Hook`、`API-Desktop-Tools` 和 `API-Render-Tools`。

若需使用 ASM-Framework 当前工作树，先在 ASM-Framework 仓库执行：

```bash
gradle publishToMavenLocal -PreleaseVersion=local -PunsignedLocal
```

再在本仓库执行：

```bash
gradle build publishToMavenLocal -PasmLocal
```

游戏后端使用 `-PframeworkLocal` 消费本地制品。框架模块坐标形式为 `com.github.RELAY-CN.RustedWarfare-Framework-Api:<模块>:<版本>`；本地版本为 `local`，远端提交版本需另外确认对应制品存在。模块改名和新 UI 契约不能直接套用到旧远端提交上。

只修改公共契约时可先执行 `gradle :API:test`；后端组包、宿主运行、Android 设备及 RmlUi 原生库仍需各自验证。
