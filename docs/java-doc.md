# Java-Doc

在仓库根目录运行 `gradle :Java-Doc:dokkaGenerateHtml`，然后用浏览器打开 `Java-Doc/pages/snapshot/index.html`。首页按五个 API 与工具模块列出类型。

`RenderBackend` 与 `GameGL` 位于 `API`；`GameClient`、`GameUi` 和 `GameUiController` 位于该模块的 `kim.der.relaycn.rwframework.ui` 包。

聚合配置位于 [Java-Doc/build.gradle.kts](../Java-Doc/build.gradle.kts)，覆盖 `API`、`API-Desktop-Hook`、`API-Desktop-Tools`、`API-Mobile-Hook` 和 `API-Render-Tools`。RW-HPS 与 libGDX 共用的 `GameFrameListener` 位于 `API` 的 `kim.der.relaycn.rwframework.protocol` 包。正文来自各模块源码与 KDoc，生成页面保留在本地，不纳入版本控制。

[返回 README](../README.md) · [UI 接入教程](ui.md)
