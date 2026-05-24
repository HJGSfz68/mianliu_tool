# 免流工具箱

`免流工具箱` 是一个基于 `Kotlin + WebView + App Widget` 开发的安卓工具应用。

它包含两部分能力：
- 主应用：集中提供链接预览、测速、跑流和模块入口
- 桌面小组件：直接在桌面控制 CLNC 模块，并显示当前公网 IP 和归属地

## 本次更新

这次版本在原始 GitHub 项目的基础上，合并了桌面小组件能力，并做了无 root 的 app 侧控制整理。

新增内容：
- 新增桌面小组件
- 小组件支持 `启动`、`停止`、`刷新`、`打开 Web 控制台`
- 小组件按钮改为调用本地 WebUI 接口控制
- app 自身不再直接执行 `su` 或 root 命令
- 小组件支持显示当前运营商外网 IP
- 小组件支持显示 IP 归属地，例如 `中国江苏南京`
- 无网络时显示 `无网络`

## 功能特性

主应用功能：
- 首次启动输入自定义网址
- 输入后保存到本地，下次启动直接进入主页
- 主页顶部加载 `https://tool.lu/netcard/`
- 主页中部展示自定义网址预览
- 提供 `测速`、`跑流`、`模块配套` 三个应用内入口
- 主页支持整体下拉刷新
- 外部页面支持应用内下拉刷新
- 模拟器环境下自动把 `127.0.0.1:666` 映射为 `10.0.2.2:666`

小组件功能：
- 桌面显示当前公网 IP
- 桌面显示 IP 归属地
- 右上角刷新网络信息和模块状态
- 一键启动 CLNC
- 一键停止 CLNC
- 一键打开本地 Web 控制台

## 小组件控制方式

小组件当前采用和 CLNC Magisk 模块网页控制台相同的控制链路。

控制接口：
- `http://127.0.0.1:666/cgi-bin/run.sh?action=start`
- `http://127.0.0.1:666/cgi-bin/run.sh?action=stop`
- `http://127.0.0.1:666/cgi-bin/run.sh?action=status`

这意味着：
- app 本身不负责 root 提权
- app 本身不直接执行 `CuteBi start/stop`
- 真正的底层控制由已安装的 CLNC Magisk 模块负责

## 依赖前提

桌面小组件正常工作需要设备上已经安装并正常运行 CLNC Magisk 模块。

相关模块仓库：
- `https://github.com/HJGSfz68/clnc-magisk-module`

模块需满足：
- 设备已安装 Magisk 模块
- 本地 WebUI 可访问
- 本机地址 `http://127.0.0.1:666` 正常打开

如果本地 WebUI 本身不可用：
- 小组件无法真正启动或停止模块
- 小组件状态可能无法同步到真实模块状态

## 技术栈

- Kotlin
- Android SDK 34
- ViewBinding
- Material Components
- WebView
- SwipeRefreshLayout
- App Widget
- HttpURLConnection

## 项目结构

核心页面：
- `app/src/main/java/com/example/networktoolapp/MainActivity.kt`
- `app/src/main/java/com/example/networktoolapp/WebViewActivity.kt`

小组件逻辑：
- `app/src/main/java/com/example/networktoolapp/ClncWidgetProvider.kt`
- `app/src/main/res/layout/widget_layout.xml`
- `app/src/main/res/xml/widget_info.xml`

主界面布局：
- `app/src/main/res/layout/activity_main.xml`
- `app/src/main/res/layout/activity_webview.xml`

小组件资源：
- `app/src/main/res/drawable/btn_open.xml`
- `app/src/main/res/drawable/btn_start.xml`
- `app/src/main/res/drawable/btn_stop.xml`
- `app/src/main/res/drawable/widget_background.xml`

## 本地构建

1. 安装 Android Studio，或配置好 Android SDK 与 JDK 17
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

主应用：
- 首次输入的网址会被持久化保存
- 当前版本按需求保持为单次确认后长期使用
- 若需要更换输入网址，可卸载后重新安装

小组件：
- 先确认模块网页 `http://127.0.0.1:666` 可以正常打开
- 长按桌面添加小组件
- 点击 `启动` 和 `停止` 控制模块
- 点击右上角刷新当前公网 IP、归属地和运行状态

## 说明

- 一些网站在浏览器 `iframe` 中会受安全策略限制，安卓 `WebView` 更适合这个场景
- `模块配套` 页面依赖目标地址本身可访问
- 小组件显示的 IP 为当前运营商外网出口 IP
- 小组件显示的归属地来自公网 IP 查询结果
