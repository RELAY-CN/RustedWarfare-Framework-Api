# Rusted Warfare Framework API

Framework 为桌面、Android 和无头宿主提供共享接口。界面通过 `GameClient` 提交操作，`GameUiController` 把快照和事件送回渲染线程。构建工具用 ASM-Framework 改写桌面游戏调用。

[模块与后端接入](docs/integration.md) · [实现可替换 UI](docs/ui.md) · [插件与协议扩展](docs/plugins.md) · [生成 Java-Doc](docs/java-doc.md)

![Framework 架构示意：GameUi 经公共业务契约连接游戏，平台宿主管理生命周期](docs/images/framework.svg)

## 模块

| 模块 | 职责 |
| --- | --- |
| [API](API/README.md) | 业务、UI 与帧回调契约、插件生命周期与设置事务、可替换协议，以及 `GameGL` / `RenderBackend` |
| [API-Desktop-Hook](API-Desktop-Hook/README.md) | 原桌面宿主的启动、字体、音频、纹理等 Mixin |
| [API-Mobile-Hook](API-Mobile-Hook/README.md) | 校验指定 Android APK，改写 DEX 中的 GLES20 静态调用 |
| [API-Desktop-Tools](API-Desktop-Tools/README.md) | 校验原版桌面 JAR、应用补丁并组包，提供桌面原生类编译签名 |
| [API-Render-Tools](API-Render-Tools/README.md) | 桌面 GL / Android GLES20 共用的静态调用重定向规则 |
| [Java-Doc](docs/java-doc.md) | 聚合五个 API 与工具模块的类型和接口文档 |

模块名与 Gradle 路径区分大小写。

## 使用 Framework 的项目

- **RustedWarfare-For-libGDX** 的 Desktop 和 Android 宿主共用 `API` 的业务、界面、插件、协议与渲染契约，分别接入桌面和移动端构建工具。
- **RW-HPS (IronCore)** 的 `Game-Headless` 与 `Server-Core` 接入同一个 `API` 的 `GameFrameListener`。房间、玩家与脚本由 HPS 管理。

`Game-Headless` 实现 `GameRenderer.Disabled`，在创建引擎前选择空画布。构建时，`HeadlessGameArchive` 剔除桌面入口、Slick 和 LWJGL，`DesktopNativeSignatures` 从裁剪后的归档生成仅供编译的签名。具体接入步骤见[集成说明](docs/integration.md#rw-hps-ironcore)。

## 先接入业务与 UI 契约

构建使用 JDK 17 或更新版本，仓库 Wrapper 固定 Gradle 9.2.1；本地 Gradle 应采用兼容版本。JitPack 使用 OpenJDK 17。各模块的目标字节码版本由各自构建配置声明，不应把构建 JDK 当作所有宿主的最低运行版本。

在框架仓库运行 `gradle build`。跨项目接入时，在消费方的 `build.gradle.kts` 中将框架模块限定到 JitPack，并固定同一提交。

```kotlin
repositories {
    mavenCentral()
    exclusiveContent {
        forRepository { maven("https://jitpack.io") }
        filter {
            includeGroup("com.github.RELAY-CN.RustedWarfare-Framework-Api")
            includeModule("com.github.RELAY-CN", "ASM-Framework")
        }
    }
}
dependencies {
    implementation("com.github.RELAY-CN.RustedWarfare-Framework-Api:API:39fed5bdd5")
}
```

升级时先确认所需模块已在 JitPack 发布，再更新消费方的版本。见[依赖版本与验证](docs/integration.md#依赖版本与验证)。

宿主在渲染线程装入 UI，后续转发生命周期与输入：

```kotlin
import kim.der.relaycn.rwframework.ui.*

fun attachUi(client: GameClient, host: UiHost, ui: GameUi): GameUiController {
    // 宿主负责保证本函数及 controller 的后续调用均在渲染线程执行。
    return GameUiController(client, host).also { it.replace(ui) }
}
```

替换 UI 不会关闭 `GameClient`，也不意味着离开房间。线程、订阅、输入及失败处理约束见[UI 接入教程](docs/ui.md)。

## 后端接入

libGDX 的桌面和 Android 宿主实现 `GameClient` 与 `UiHost`，界面通过公共契约使用游戏功能。Scene2D 和 [RmlUi](https://github.com/mikke89/RmlUi) 共用这套接口；窗口、Activity、原生库与输入适配由宿主提供。

兼容原版宿主的 Hook 和独立宿主的接入方式见[集成说明](docs/integration.md)。
