# Java-Doc

在仓库根目录运行 `gradle :Java-Doc:dokkaGenerateHtml`，然后用浏览器打开 `Java-Doc/pages/snapshot/index.html`。首页按五个模块列出类型。

`RenderBackend` 与 `GameGL` 位于 `API`；`GameClient`、`GameUi` 和 `GameUiController` 位于该模块的 `kim.der.relaycn.rwframework.ui` 包。

`Java-Doc` 只跟踪生成配置 `build.gradle.kts`，生成的页面保留在本地，不纳入版本控制。

[返回 README](../README.md) · [UI 接入教程](ui.md)
