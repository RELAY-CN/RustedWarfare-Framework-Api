# 插件与协议扩展

[返回 README](../README.md) · [UI 契约](ui.md)

`GamePlugin` 可以注册界面工厂、设置项和协议工厂。接入插件机制的宿主提供平台服务、发现插件并创建 `PluginManager`；框架管理依赖顺序、注册冲突和使用租约。框架提供这些契约，具体宿主是否支持外部插件及哪些插件已随包发布，应查阅对应宿主版本的文档。

![插件注册、租约和业务扩展之间的关系](images/plugins.svg)

## 发现与装载

插件实现 `GamePlugin`，提供无参构造，并在 JAR 资源 `META-INF/services/kim.der.relaycn.rwframework.plugin.GamePlugin` 中写入完整类名。`PluginDescriptor` 的 `id` 唯一，`apiVersion` 当前为 `1`；`requires` 是其他插件的 ID 集合。

宿主使用自己的 ClassLoader 发现实现，再调用 `loadAll`。缺失依赖、循环依赖、API 版本不匹配或重复 ID 会在调用插件前被拒绝。批次中某个 `load` 失败时，框架关闭该插件和本批已经加载的插件，保留此前已成功加载的批次。

```kotlin
import java.util.ServiceLoader
import kim.der.relaycn.rwframework.plugin.*
import kim.der.relaycn.rwframework.ui.*

fun loadPlugins(base: GameClient, host: UiHost, loader: ClassLoader): PluginManager {
    val services = PluginServices(mapOf(GameClient::class.java to base, UiHost::class.java to host))
    val manager = PluginManager(services)
    try {
        manager.loadAll(ServiceLoader.load(GamePlugin::class.java, loader).toList())
        return manager
    } catch (failure: Throwable) {
        try { manager.close() } catch (cleanup: Throwable) { failure.addSuppressed(cleanup) }
        throw failure
    }
}
```

`PluginContext.services` 按接口类型查找宿主能力。`require` 在缺少能力时明确失败，`find` 用于真正可选的服务。插件只可在 `load` 调用期间注册贡献；整个批次加载完成后，宿主才能创建 UI、协议或装饰客户端。

桌面 JAR 和 Android DEX 的查找目录、代码加载器和安装方式由宿主定义。框架不会将普通 JVM JAR 自动转换为 Android DEX。插件在宿主进程内执行，拥有宿主的权限。

## 界面与生命周期

`registerUi(factory)` 注册稳定的界面 ID。宿主通过 `manager.createUi(id)` 获取带租约的实例，再交给 `GameUiController`。创建工厂期间也持有租约，工厂不能重入卸载自身插件。`GameUi.showsGameBackground` 表示界面希望宿主显示原版背景场景。

有活动 UI、协议或设置装饰器的插件不能卸载；仍被其他插件依赖的插件也不能卸载。退出顺序为 UI Controller → 设置装饰客户端 → 协议实例 → PluginManager → 可关闭的平台插件 ClassLoader。原始业务客户端由宿主管理，关闭 UI 或装饰客户端不会关闭它。

创建管理器的线程就是宿主线程；装载、创建、卸载和关闭均须在该线程执行。设置提交通过 `UiHost.post` 串行调度。装饰器关闭后，已排队的设置提交在执行时返回 `Rejected`；已经排队的旧订阅事件不会发给新订阅者。

## 扩展设置

插件在 `load` 中调用 `registerSettings(provider)`。每个 `GameSetting.id` 必须以插件 ID 加 `.` 开头；命名空间和插件间重复 ID 在注册时检查，与原生设置的冲突在合并快照时检查。`snapshot` 提供当前值，`prepare(values)` 先校验并返回 `SettingsTransaction`，此时不得修改设置。

宿主通过 `manager.decorateClient(base, host)` 将插件设置并入同一份 `GameSnapshot`，现有 UI 无需知道提供方。原生设置优先使用 `PluginServices` 中的 `GameSettings` 服务，未注册时再使用委托客户端实现的 `GameSettings`。

一次 `ApplySettings` 在同一个宿主调用内完成全部 prepare 和 commit。任意 commit 失败会逆序 rollback，包括部分写入后失败的事务；最后始终 close。`rollback` 必须恢复旧值及其持久化状态，不能只恢复 UI 快照。

如果所有 commit 已成功，之后的 close 失败不会改变“已保存”的结果。`SettingsTransactions.commit` 单独返回清理异常，调用方必须报告；`PluginGameClient` 会发送“设置已保存”的诊断通知。提交失败、回滚失败和清理失败的异常链均保留。

## 替换协议

`registerProtocol(factory)` 注册 `GameProtocolFactory`。`GameProtocol` 实现完整 `GameClient`，另有 `beforeFrame`、`afterFrame` 和 `close`。宿主选择并创建协议后，用它承接 UI 业务，再对它装饰插件设置。

`preferred` 允许插件声明默认协议。多个协议同时声明默认时，`preferredProtocol` 报错，要求宿主显式选择。协议工厂 ID 不存在也会直接失败。协议实现负责握手、房间生命周期、命令授权和断线清理；帧回调本身不会自动禁止原版引擎模拟，平台必须提供并落实相应引擎能力。
