# API

Framework 的公共契约模块，为游戏宿主、界面和插件提供业务命令、状态快照、生命周期及渲染接口。宿主实现游戏与平台能力，UI 通过这些接口调用业务。

[项目概览](../README.md) · [UI 接入](../docs/ui.md) · [插件与协议](../docs/plugins.md)

![公共契约连接 UI、平台宿主与原版游戏](../docs/images/framework.svg)

## 主要入口

| 入口 | 用途 |
| --- | --- |
| `GameClient` | 提交命令、读取快照和订阅业务事件 |
| `GameUi`、`UiHost`、`GameUiController` | 展示、平台调度、输入和 UI 生命周期 |
| `GameContent` | 宿主提供的地图、存档、回放等内容能力 |
| `PluginDeclaration`、`PluginManager` | 声明发现、按需装载、注册与使用租约 |
| `GameProtocol` | 可替换的协议客户端 |
| `GameFrameListener` | 桌面、Android 和无头宿主共用的同步帧回调 |
| `FrameCapture` | 在支持的宿主中请求下一幅合成帧的像素 |
| `GameRenderer` | 每个宿主选择渲染方式。`WithBackend` 提供非空图形后端，`Disabled` 表示不创建图形上下文或渲染资源 |
| `GameGL`、`RenderBackend` | 静态绘图桥与平台实现 |

源码位于 `src/main/kotlin/kim/der/relaycn/rwframework/`。UI 的订阅、切换和线程约束见 UI 接入文档，插件声明格式见插件文档。

`RustedWarfare-For-libGDX` 的 Desktop、Android 与 RW-HPS (IronCore) 共用本模块。`GameProtocol` 继承 `GameFrameListener`，独立帧监听器可以直接实现该接口。宿主在帧线程同步派发，步长以秒为单位。

RW-HPS 管理房间、玩家及脚本。桌面原生类签名由 [API-Desktop-Tools](../API-Desktop-Tools/README.md) 在引擎构建时生成。

## 构建与接入

从仓库根目录运行，环境要求见根 README。

```bash
gradle :API:test :API:jar :API:publishToMavenLocal
```

JAR 位于 `API/build/libs/`，默认本地坐标为 `com.github.RELAY-CN.RustedWarfare-Framework-Api:API:local`。版本可由 `frameworkVersion` 指定。模块继承根构建配置，目标字节码为 Java 8。

宿主须串行执行游戏命令，并在渲染线程调用 Controller。使用 `GameGL` 时，发行包应登记恰好一个 `RenderBackend` 服务实现。接口和类型文档可通过 [Java-Doc](../docs/java-doc.md) 生成。
