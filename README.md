# Android 示例

一个单模块、可运行的 Android 平台要素示例。使用 Kotlin、Jetpack Compose 和 Material 3；用待办清单提供实际数据，并通过「组件」页演示平台能力。最低 Android 8.0（API 26），目标 API 35。

## 运行和下载

使用 Android Studio 打开仓库根目录，安装 Android SDK 35，以 JDK 17 同步并运行 `app`。也可在命令行运行：

```sh
./gradlew testDebugUnitTest assembleDebug
```

APK 位于 `app/build/outputs/apk/debug/app-debug.apk`。每次推送、提交 PR 或手动运行 [Android APK 工作流](../../actions/workflows/build-apk.yml)，GitHub Actions 都会运行单元测试、模拟器冒烟测试并构建 APK；打开对应运行记录，在 Artifacts 下载 `android-example-debug`。工作流文件只放在 `.github/workflows/`；构建产物不会提交到仓库。该 APK 使用调试签名，不能作为正式发布包。

## 示例索引

| 平台要素 / 常见能力 | 如何体验 | 主要代码 |
| --- | --- | --- |
| Activity、生命周期、页面 | 单 Activity；底部导航、详情编辑、返回和深链接 | `MainActivity.kt`、`ui/AppScreen.kt` |
| Material 3 UI | 列表、搜索、筛选、表单、按钮、对话框、提示、浅色/深色与动态取色 | `ui/TasksScreen.kt`、`ui/SettingsScreen.kt` |
| 状态与架构 | ViewModel、单向数据流、Flow、协程、页面状态恢复 | `ui/AppViewModel.kt` |
| 本地数据 | Room 增删改查；DataStore 持久化外观设置 | `data/AppData.kt` |
| 启动型 Service | 「组件 → 启动型 Service」：从可见页面启动，2 秒后自动停止 | `platform/Services.kt` |
| 绑定型 Service | 「组件 → 绑定型 Service」：绑定、调用本地 Binder 和解除绑定 | `platform/Services.kt` |
| 前台 Service | 「组件 → 前台 Service」：有通知、可停止，20 秒后自动结束；Android 14+ 使用 `shortService` | `platform/Services.kt` |
| 后台服务与后台工作 | 启动型示例展示短任务；可延迟、需要可靠调度的工作使用 WorkManager | `platform/Services.kt`、`platform/Reminders.kt` |
| BroadcastReceiver | 提醒通知中的「10 分钟后再提醒」通过私有接收器重新安排任务 | `platform/Reminders.kt` |
| ContentProvider | 分享清单时，FileProvider 以临时 URI 权限共享缓存文件 | `AndroidManifest.xml`、`res/xml/file_paths.xml` |
| 通知、权限和后台调度 | 用户主动安排提醒；Android 13+ 按需请求通知权限 | `ui/ComponentsScreen.kt`、`platform/Reminders.kt` |
| 文件和系统选择器 | 导出/导入 JSON；导入前校验，追加而不覆盖原有记录 | `data/AppData.kt` |
| 网络 | HTTPS 请求示例，展示加载结果和错误 | `ui/AppViewModel.kt` |
| 自动构建与测试 | Actions 运行筛选单元测试、模拟器上的保存与绑定服务测试，构建并上传 APK | `.github/workflows/build-apk.yml`、`app/src/test/`、`app/src/androidTest/` |

Android 的四大应用组件是 Activity、Service、BroadcastReceiver 和 ContentProvider。Service 可通过 **started** 或 **bound** 管理生命周期，也可以以前台或后台方式运行；这些是相互交叉的维度，并非四种互斥的服务。Service 的回调默认运行在主线程，耗时工作须转移到协程等后台执行。Android 8+ 限制应用在后台运行普通后台服务；可靠的延迟任务使用 WorkManager。前台服务应当由用户可感知的任务使用，Android 14+ 需要声明匹配的前台服务类型；本项目仅演示 `shortService`，不代表相机、位置或媒体等其他类型的权限条件。

系统可能延迟 WorkManager；5 秒不是精确定时。通知被拒绝或关闭时提醒不会显示。绑定服务只在客户端绑定期间存在。导入最多 5000 条、文件最多约 2 MB，重复导入会追加重复项目。网络示例请求 `https://example.com/`，离线或无法访问时会显示错误。

深链接示例（将 `1` 换成已存在的待办 ID）：

```sh
adb shell am start -a android.intent.action.VIEW -d 'androidexample://task/1' com.example.androidexample
```

## 目录

```text
app/src/main/java/com/example/androidexample/
  data/       Room、DataStore 和数据模型
  platform/   Service、BroadcastReceiver、WorkManager 和通知
  ui/         Material 3 页面、导航、主题、ViewModel
app/src/main/AndroidManifest.xml   组件、权限、深链接和 FileProvider
app/src/test/                      单元测试
.github/workflows/                 GitHub Actions
gradle/wrapper/                    固定版本的 Gradle Wrapper
```

这是常见基础能力的可运行起点，并非 Android 全部 API 的罗列。相机、位置、蓝牙、账号、支付、远程推送等需根据具体产品和权限要求另外接入。

## Android 官方资料

- [应用组件基础](https://developer.android.com/guide/components/fundamentals)
- [服务概览](https://developer.android.com/develop/background-work/services)、[绑定服务](https://developer.android.com/develop/background-work/services/bound-services)、[前台服务类型](https://developer.android.com/develop/background-work/services/fgs/service-types)
- [后台工作](https://developer.android.com/develop/background-work/background-tasks)、[WorkManager](https://developer.android.com/topic/libraries/architecture/workmanager)
- [应用架构](https://developer.android.com/topic/architecture)、[Compose 与 Material 3](https://developer.android.com/develop/ui/compose/designsystems/material3)
- [安全共享文件](https://developer.android.com/training/secure-file-sharing)、[通知权限](https://developer.android.com/develop/ui/views/notifications/notification-permission)
