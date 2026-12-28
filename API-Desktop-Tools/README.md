# API-Desktop-Tools

桌面游戏的构建期补丁与组包工具。它校验原版 `game-lib.jar`，应用 Desktop Hook 和绘图调用重定向，合并宿主运行时，输出补丁记录，并为 RW-HPS (IronCore) 的 `Game-Headless` 生成原生类编译签名。

[项目概览](../README.md) · [集成与版本](../docs/integration.md) · [桌面 Hook](../API-Desktop-Hook/README.md) · [绘图变换](../API-Render-Tools/README.md)

![桌面组包工具将 Hook 与绘图变换接入平台宿主](../docs/images/framework.svg)

## 调用入口

源码位于 `src/main/kotlin/kim/der/relaycn/rwframework/patch/`。

| 入口 | 参数或用途 |
| --- | --- |
| `DesktopGameCli` | 原版目录、输出 JAR、一个或多个后端 JAR |
| `HostedGameCli` | 原版目录、输出 JAR、宿主主类、运行时 JAR |
| `DesktopGameJar.build` | 在组包流程中提供自定义变换 |
| `HeadlessGameArchive` | 1.15 桌面库 ZIP、无头库 ZIP 输出路径。保留视图、菜单、HTTP 和输入适配，校验保留的游戏类对桌面类型的引用 |
| `DesktopNativeSignatures` | 包含桌面原生 JAR 的 ZIP、输出签名 JAR 路径 |

CLI 主类由消费方配置 Java classpath 调用。libGDX 的 `Desktop:bundleGame` 使用 `HostedGameCli`。模块未配置通用 `run` 任务。

## 构建与产物

从仓库根目录运行。

```bash
gradle :API-Desktop-Tools:test :API-Desktop-Tools:jar
```

工具 JAR 位于 `API-Desktop-Tools/build/libs/`，目标字节码为 Java 17。执行 CLI 时需要 `API-Desktop-Hook`、`API-Render-Tools` 和 ASM-Framework 等运行时依赖。

HPS 的 `generateNativeSignatures` 用 `DesktopNativeSignatures` 处理 `Game-Headless` 的 `libs.zip`。后置 JAR 覆盖前面的同名类，与房间加载顺序一致。生成器保留类型、字段、常量、注解、泛型及方法签名，移除方法体。生成的 JAR 仅用于 `compileOnlyApi`，执行原生代码时由房间加载原始归档。

组包要求匹配的原版 1.15 输入，输出路径必须位于原版目录之外。成功产物包含 `META-INF/rw-patches.txt`，输出目录另有 `patches.txt`。校验摘要和受保护包规则见 `DesktopGameJar`。
