# API-Mobile-Hook

Android 1.15 的构建工具模块，负责原版 APK 校验、DEX 绘图调用转换，以及独立 libGDX 宿主所需的 Manifest 和资源表处理。

[项目概览](../README.md) · [Android 接入说明](../docs/integration.md) · [共用绘图变换](../API-Render-Tools/README.md)

![Android 补丁工具将原版绘图调用连接到公共渲染契约](../docs/images/framework.svg)

## 工具入口

源码位于 `src/main/kotlin/kim/der/relaycn/rwframework/pe/`。

| 入口 | 输入与输出 |
| --- | --- |
| `AndroidGameDex` | 读取指定 APK，输出重定向 GLES20 调用后的 DEX |
| `HostedAndroidApk` | 读取原 APK、输出目录和应用 ID，生成宿主 Manifest 与 DEX |
| `AndroidResourceTable` | 合并原 APK 与 aapt2 链接 APK 的资源表，保留附加翻译包 |

宿主启动和插件选择 Activity 由 `HostedAndroidApk` 固定。完整 APK 的资源合并、对齐和签名由消费方安排，集成顺序见接入说明。

## 构建与 DEX 转换

从仓库根目录运行，工具目标字节码为 Java 17。

```bash
gradle :API-Mobile-Hook:test :API-Mobile-Hook:jar
gradle :API-Mobile-Hook:patchAndroidDex -PoriginalApk=/games/RustedWarfare-1.15.apk
```

模块 JAR 位于 `API-Mobile-Hook/build/libs/`，转换任务输出 `API-Mobile-Hook/build/game/classes.dex`。输入 APK 必须符合源码中固定的摘要。未命中预期绘图调用、类集合变化或不支持的资源编码都会使处理失败。
