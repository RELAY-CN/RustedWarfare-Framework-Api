# 插件与协议扩展

[返回 README](../README.md) · [UI 契约](ui.md)

`GamePlugin` 可以注册界面工厂、设置项和协议工厂。接入插件机制的宿主提供平台服务、发现插件并创建 `PluginManager`；框架管理依赖顺序、注册冲突和使用租约。框架提供这些契约，具体宿主是否支持外部插件及哪些插件已随包发布，应查阅对应宿主版本的文档。

![插件注册、租约和业务扩展之间的关系](images/plugins.svg)

## 发现与装载

外置插件入口继承 `BaseGamePlugin`，提供公开无参构造，并在 JAR/APK 资源 `META-INF/services/kim.der.relaycn.rwframework.plugin.GamePlugin` 中写入完整类名。宿主只读取这个文本索引，不通过 `ServiceLoader` 提前实例化入口。

每个入口还必须提供唯一的 UTF-8 声明 `META-INF/rw-plugins/<全限定入口类名>.properties`，例如：

```properties
id=example.ui
version=1.0
apiVersion=1
entryPoint=example.ui.ExampleUiPlugin
uiIds=example-ui
```

`id` 唯一，`apiVersion` 当前为 `1`。可选的 `requires`、`uiIds`、`protocolIds` 是逗号分隔的 ID；省略代表空集合。声明中的 descriptor 和贡献 ID 必须与实例完全一致，不允许未知字段、重复或空列表项。旧的 `GameUiFactory` 索引不能替代插件声明。

宿主先调用 `PluginDeclaration.discover` 读取声明，再将用户选定的插件 ID 传给 `loadDeclared`。所选插件及其依赖的 API、依赖关系、基类和公开构造器全部校验后，才按依赖顺序构造并加载；未选插件不执行静态初始化或构造。构造、`load` 或声明一致性校验失败时，框架关闭本批已取得的实例并回滚注册，保留此前批次。宿主直接提供已有实例时仍可使用 `loadAll`，但它不能提供实例化前校验。

```kotlin
import kim.der.relaycn.rwframework.plugin.*
import kim.der.relaycn.rwframework.ui.*

fun loadPlugins(base: GameClient, host: UiHost, loader: ClassLoader, selectedIds: Set<String>): PluginManager {
    val services = PluginServices(mapOf(GameClient::class.java to base, UiHost::class.java to host))
    val manager = PluginManager(services)
    try {
        manager.loadDeclared(PluginDeclaration.discover(loader), selectedIds, loader)
        return manager
    } catch (failure: Throwable) {
        try { manager.close() } catch (cleanup: Throwable) { failure.addSuppressed(cleanup) }
        throw failure
    }
}
```

`PluginContext.services` 按接口类型查找宿主能力。`require` 在缺少能力时明确失败，`find` 用于真正可选的服务。插件只可在 `load` 调用期间注册贡献；整个批次加载完成后，宿主才能创建 UI、协议或装饰客户端。

桌面 JAR 和 Android DEX 的查找目录、代码加载器和安装方式由宿主定义。框架不会将普通 JVM JAR 自动转换为 Android DEX。构造器只应初始化字段，资源获取应放在 `load`，并在失败或关闭时释放。基类检查不是安全沙箱：插件在宿主进程内执行，拥有宿主的权限。

## 帧采样

需要像素的插件可通过 `context.services.find(FrameCapture::class.java)` 获取 `kim.der.relaycn.rwframework.capture.FrameCapture`。调用 `request()` 后在工作线程等待 `Future<CapturedFrame>`。一次只接受一个未完成请求，宿主暂停或关闭时取消该请求。

采样发生在引擎及 UI 合成完成后。`width`、`height` 是物理像素尺寸，`logicalWidth`、`logicalHeight` 是输入坐标空间尺寸。每次返回独立的 RGBA8888 字节数组，按顶行优先紧排。采样请求与模拟推进无关，录像编码由插件或其消费者处理。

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

需要展示场景、存档等内容的协议同时实现 `GameContent`，按当前会话阶段声明可用操作。`createProtocol` 返回的租约保留这一接口，`decorateClient` 据此校验并转发请求。

`preferred` 允许插件声明默认协议。多个协议同时声明默认时，`preferredProtocol` 报错，要求宿主显式选择。协议工厂 ID 不存在也会直接失败。协议实现负责握手、房间生命周期、命令授权和断线清理；帧回调本身不会自动禁止原版引擎模拟，平台必须提供并落实相应引擎能力。

可替换联机协议使用 `GameProtocolHost` 发布通用引擎能力。支持该能力的宿主必须将它按精确类型注册到 `PluginServices`，并通过宿主类加载器与协议插件共享同一个 Framework API 类型身份。该契约提供模拟权限切换、玩家槽位、通用单位与操作、按玩家视野生成状态所需的数据，以及原版兼容协议入口。协议网络消息、认证凭据和会话状态仍由具体插件维护。宿主缺少该服务时，选择该协议后创建实例会明确失败。

`GameProtocolHost` 的操作与同步引擎一致地运行在游戏线程。平台适配必须原子校验并执行整条玩家操作；客户端仅应用收到的完整可见帧，不能继续本地推进世界状态。
