# 实现可替换 UI

[返回 README](../README.md) · [模块集成](integration.md)

UI 只依赖 `API` 的业务契约，不持有原版引擎对象。宿主负责窗口、渲染线程与业务适配，UI 负责展示和输入；切换 UI 无需更换游戏连接。

## 数据与命令

`GameClient.snapshot()` 返回当前 `GameSnapshot`；`subscribe()` 产生快照和事件订阅，并返回需要关闭的 `Subscription`。`submit()` 异步提交 `GameCommand`，由客户端实现将业务操作串行送入引擎线程。

快照包含阶段、玩家名、房间、地图和设置。命令覆盖建房 / 加入、房间配置、玩家管理、开始游戏、暂停 / 恢复、聊天与设置；事件用于聊天、提示、错误和加载进度。字段定义分别见 [GameSnapshot.kt](../API/src/main/kotlin/kim/der/relaycn/rwframework/ui/model/GameSnapshot.kt)、[GameCommand.kt](../API/src/main/kotlin/kim/der/relaycn/rwframework/ui/command/GameCommand.kt) 和 [GameEvent.kt](../API/src/main/kotlin/kim/der/relaycn/rwframework/ui/event/GameEvent.kt)。

下面是可放入 UI 模块的建房操作。回调不假定运行于渲染线程，显示结果前通过宿主调度：

```kotlin
import kim.der.relaycn.rwframework.ui.*

fun hostRoom(client: GameClient, host: UiHost, playerName: String, show: (String) -> Unit) {
    client.submit(GameCommand.HostRoom(playerName = playerName)) { result ->
        host.post(Runnable {
            when (result) {
                CommandResult.Success -> show("房间已创建")
                is CommandResult.Rejected -> show(result.message)
            }
        })
    }
}
```

`CommandResult.Success` 表示业务动作完成。对于 `JoinServer`，必须等待入房握手成功，不能仅凭 TCP 建连就报告成功。UI 不应自行把拒绝结果改成成功。

示例中的 `show` 由当前 UI 提供；实际 UI 还需在关闭后忽略自己发起的命令 / 文本输入回调。Controller 的代次保护只覆盖它所管理的业务订阅，不覆盖 UI 自行注册的异步回调。

## 装入和替换

宿主提供 `GameClient`、`UiHost` 和具体 `GameUi` 实例，在渲染线程执行：

```kotlin
import kim.der.relaycn.rwframework.ui.*

fun installUi(client: GameClient, host: UiHost, ui: GameUi): GameUiController {
    return GameUiController(client, host).also { it.replace(ui) }
}
```

随后在宿主对应回调中转发 `resize(width, height)`、`render(deltaSeconds)`、`input(event)`、`pause()`、`resume()` 和 `close()`。调用 `replace(nextUi)` 切换实例；每次提供一个新实例，重复装入当前实例会失败。

实际顺序由 [GameUiController.kt](../API/src/main/kotlin/kim/der/relaycn/rwframework/ui/GameUiController.kt) 决定：

1. 递增订阅代次，退订并关闭旧 UI。
2. 对新 UI 调用 `attach(client, host)`、`resize(host.width, host.height)`。
3. 订阅业务变化，并立即交付 `client.snapshot()`。
4. 如果宿主已暂停，新实例也会收到 `pause()`。

订阅事件通过 `UiHost.post` 进入渲染线程。切换前已排队的旧订阅事件会被代次检查丢弃，不能流入新 UI。暂停时 Controller 不渲染、不消费输入，但业务订阅仍然存在。

替换过程先释放旧 UI；新 UI 初始化失败时会清理新实例并向调用方抛出异常，不恢复旧 UI。`close()` 只分离 UI 和订阅，不关闭 `GameClient`；退出游戏或离开房间由宿主 / 业务命令明确决定。

## 线程与输入约束

- 宿主必须在渲染线程调用 Controller 的所有方法；Controller 本身不提供并发互斥。
- `UiHost.post` 的实现须把动作送入宿主渲染线程。业务客户端可以从引擎线程通知监听器。
- `GameUi.attach`、快照 / 事件、绘制、输入和释放均在渲染线程执行。释放自己的订阅和图形资源，避免跨线程直接操作 UI。
- `UiInput` 的键码使用 Android / libGDX 公共键码，坐标原点在窗口左上角。`input()` 返回 `true` 表示 UI 消费了输入，宿主据此决定是否继续传给游戏。
- `UiHost` 提供宽高、密度、文本输入请求和退出请求；平台功能由宿主实现。参数见 [UiHost.kt](../API/src/main/kotlin/kim/der/relaycn/rwframework/ui/UiHost.kt)。

## 提供另一个 UI 后端

实现 `GameUiFactory`，提供稳定 `id`，由 `create()` 返回新 `GameUi`。libGDX 的声明式插件宿主要求通过 `BaseGamePlugin` 注册工厂，并提供插件入口索引，在插件声明的 `uiIds` 中列出该工厂的 `id`，具体格式见[插件发现与装载](plugins.md#发现与装载)。宿主只构造选中的插件及其依赖。

接入 `PluginManager` 的宿主通过管理器选择与创建 UI，确保使用租约生效。旧宿主采用的 `META-INF/services/kim.der.relaycn.rwframework.ui.GameUiFactory` 索引不能替代当前插件声明；维护旧版本时需核对其发现机制。以下示例要求管理器已完成所选插件的装载：

```kotlin
import kim.der.relaycn.rwframework.plugin.PluginManager
import kim.der.relaycn.rwframework.ui.*

fun selectUi(manager: PluginManager, defaultId: String): GameUi {
    return manager.createUi(System.getProperty("rw.ui", defaultId))
}
```

libGDX 项目提供的 `classic`（提交 `ac597bf` 的默认界面）、`libgdx`（标准 Scene2D）和 `rmlui` 界面不随本仓库的 `API` 制品提供；具体发现方式与可选 ID 以所使用的宿主版本为准。RmlUi 的原生库、绘制和输入适配位于该项目的 `RmlUi` 模块。参见[插件生命周期与设置扩展](plugins.md)。
