# 免流工具箱

`免流工具箱` 是一个基于 `Kotlin + Android ViewBinding + WebView` 开发的安卓工具应用，目标是把常用的链接预览、测速、跑流和模块入口集中到一个轻量界面中。

## 功能特性

- 首次启动输入自定义网址
- 输入后保存到本地，下次启动直接进入主页
- 主页顶部加载 `https://tool.lu/netcard/`
- 主页中部展示自定义网址预览
- 提供 `测速`、`跑流`、`模块配套` 三个应用内入口
- 主页支持整体下拉刷新
- 外部页面支持应用内下拉刷新
- 模拟器环境下自动把 `127.0.0.1:666` 映射为 `10.0.2.2:666`

## 技术栈

- Kotlin
- Android SDK 34
- ViewBinding
- Material Components
- WebView
- SwipeRefreshLayout

## 项目结构

- `app/src/main/java/com/example/networktoolapp/MainActivity.kt`
- `app/src/main/java/com/example/networktoolapp/WebViewActivity.kt`
- `app/src/main/res/layout/activity_main.xml`
- `app/src/main/res/layout/activity_webview.xml`
- `app/src/main/res/mipmap-*/`

## 本地构建

1. 安装 Android Studio 或配置好 Android SDK
2. 在项目根目录创建 `local.properties`
3. 写入本机 SDK 路径，例如：

```properties
sdk.dir=/Users/yourname/Library/Android/sdk
```

4. 执行构建命令：

```bash
./gradlew assembleDebug
```

5. 构建产物路径：

```bash
app/build/outputs/apk/debug/app-debug.apk
```

## 使用说明

- 首次输入的网址会被持久化保存
- 当前版本按需求保持为单次确认后长期使用
- 若需要更换输入网址，可卸载后重新安装

## 说明

- 一些网站在浏览器 `iframe` 中会受安全策略限制，安卓 `WebView` 更适合这个场景
- `模块配套` 页面依赖目标地址本身可访问
