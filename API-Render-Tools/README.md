# API-Render-Tools

桌面与 Android 补丁工具共用的绘图调用重定向规则。`GameRenderCalls` 根据 `GameGL` 的静态方法签名，将匹配的 LWJGL OpenGL 和 Android GLES20 调用转到 Framework 渲染桥。

[项目概览](../README.md) · [Desktop-Tools](../API-Desktop-Tools/README.md) · [Mobile-Hook](../API-Mobile-Hook/README.md)

![桌面和 Android 变换共用 GameGL 调用边界](../docs/images/framework.svg)

## 接入

入口为 `src/main/kotlin/kim/der/relaycn/rwframework/patch/GameRenderCalls.kt`。`transform(ByteArray)` 接收 classfile 字节并返回转换结果，规则直接从 classfile 读取，避免构建工具初始化运行时渲染后端。

覆盖范围以 `GameGL` 实际提供的方法及签名为准。桌面组包由 Desktop-Tools 调用，Android DEX 处理由 Mobile-Hook 调用。

## 构建

从仓库根目录运行。

```bash
gradle :API-Render-Tools:test :API-Render-Tools:jar
```

JAR 位于 `API-Render-Tools/build/libs/`，目标字节码为 Java 11。依赖版本及本地 ASM-Framework 切换方法见[模块集成](../docs/integration.md#本地联调与版本)。
