# Java-Doc

用 Dokka 聚合 Framework 五个 API 与工具模块的类型文档，供宿主、插件开发者及框架维护者查阅。

[项目概览](../README.md) · [文档生成说明](../docs/java-doc.md)

![聚合文档覆盖公共契约及桌面、Android 构建工具](../docs/images/framework.svg)

## 生成与浏览

在仓库根目录准备根 README 所述的 JDK、Gradle 与依赖，然后执行。

```bash
gradle :Java-Doc:dokkaGenerateHtml
```

浏览器打开 `Java-Doc/pages/snapshot/index.html`。聚合范围由本目录 `build.gradle.kts` 的 Dokka 依赖声明维护，包括 `API`、`API-Desktop-Hook`、`API-Desktop-Tools`、`API-Mobile-Hook` 和 `API-Render-Tools`。

文档内容来自各模块源码和 KDoc。生成页面保留在本地，模块 README 与构建配置纳入版本控制。
