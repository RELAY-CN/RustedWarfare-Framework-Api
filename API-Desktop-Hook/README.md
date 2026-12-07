# API-Desktop-Hook

为原版桌面 Game-Lib、Slick 和 libRocket 宿主提供 Mixin 与后端接口，覆盖启动、音频、字体、输入法、纹理和菜单接入。构建期由 Desktop-Tools 注册补丁，运行时由宿主实现 `DesktopBackend`。

[项目概览](../README.md) · [后端接入](../docs/integration.md) · [组包工具](../API-Desktop-Tools/README.md)

![桌面 Hook 在原版调用与平台渲染后端之间建立桥接](../docs/images/framework.svg)

## 入口与边界

源码位于 `src/main/kotlin/kim/der/relaycn/rwframework/desktop/`。`DesktopBackend` 提供平台回调，`DesktopHooks` 取得运行时后端，`DesktopMenuBackend` 提供菜单扩展，`AfterSwapFrameLimiter` 允许后端在交换缓冲区后限帧。

Mixin 的目标符号由 Devil Tiny 映射生成。`generateDesktopTargets` 生成 `build/generated/sources/devil/` 下的 `DesktopTargets.java`，映射版本以模块 `build.gradle` 为准。运行时登记的 `RenderBackend` 必须同时满足 `DesktopBackend` 契约。

## 构建

从仓库根目录运行。

```bash
gradle :API-Desktop-Hook:test :API-Desktop-Hook:jar
```

JAR 位于 `API-Desktop-Hook/build/libs/`，目标字节码为 Java 11。需要替换映射或联调 ASM-Framework 时，先阅读根目录的依赖配置和集成说明。生成源码由构建任务维护。
