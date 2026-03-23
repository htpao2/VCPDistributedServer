# VCP Android 节点 App

本项目是 VCP (Variable & Command Protocol) 生态系统的一个原生的 Android 客户端节点。它允许你将任何 Android 手机变成为 VCP 主服务器工作的一个“插件”节点，使云端的 AI 能够通过基础或底层的 API 直接控制这台手机。

## 1. 项目目的

通过这个 Android 应用程序，您可以将手机无缝地集成到 VCP 网络中。主控 AI 可以发送指令到该手机并执行操作，例如：
- 模拟点击屏幕。
- 滑动屏幕。
- (如果设备已 Root) 执行更底层的系统 Shell 命令。

这使得自动化手机操作、UI 测试或构建由 AI 直接驱动的手机助手成为可能。

## 2. 架构与控制模式

为了适应不同用户的需求，该 App 提供了两种级别的控制模式：

- **基础控制 (非 Root)**: 使用 Android 标准的 **无障碍服务 (AccessibilityService)**。这种模式安全、无需修改系统，可以实现大部分常规的模拟点击、滑动操作，但受到 Android 系统的安全沙盒限制。
- **高级控制 (Root)**: 手机需要预先获取 Root 权限。在此模式下，App 通过 `su` 执行底层的 `input` 甚至更强大的 Shell 命令，可以获得对手机绝对的控制权。

App 启动后，会在后台运行一个 Service，通过 WebSocket 与你配置的 VCP 主服务器保持长连接。它会将上述能力以“插件”的形式注册到 VCP 网络，并在收到 `execute_tool` 命令时调用相应的 Android API 来执行操作。

## 3. 编译与安装

由于本项目已从旧的 Node.js 版本完全重构为原生 Android 项目，您需要使用 Android 开发环境进行编译：

1. 克隆或下载此仓库。
2. 使用 **Android Studio** 打开此项目。
3. 等待 Gradle 同步完成。
4. 将您的 Android 手机通过 USB 或 Wi-Fi 调试连接到电脑。
5. 点击 Android Studio 中的 "Run" (或 `Shift+F10`) 编译并将 App 安装到您的手机上。

*您也可以直接在项目根目录下通过命令行编译 APK：*
```bash
./gradlew assembleDebug
```
编译好的 APK 位于 `app/build/outputs/apk/debug/` 目录下。

## 4. 配置与使用

### 第一步：设置 VCP 服务器信息
在当前版本的 `MainActivity.kt` 中，服务器地址和密钥是硬编码的。在实际使用前，您可能需要在代码中修改以下参数，或者后续我们会将其更新为通过 App 的 UI 界面输入：
- `SERVER_URL`: 你的 VCP 主服务器 WebSocket 地址 (例如: `ws://192.168.1.100:8088`)。
- `VCP_KEY`: 与主服务器匹配的安全密钥。

### 第二步：选择模式并启动

打开安装好的 "VCPAndroid" App：

**如果您想使用基础控制 (非 Root):**
1. 点击 **"Enable Accessibility Service"** 按钮，这会跳转到系统的无障碍设置页面。
2. 找到 "VCPAndroid" 服务并将其开启。
3. 返回 App，点击 **"Start Node (Non-Root)"** 按钮。如果连接成功，您的手机现在已作为节点注册到 VCP 网络。

**如果您想使用高级控制 (需要 Root):**
1. 确保您的手机已 Root 并且您的授权管理软件 (如 Magisk) 已准备好处理 Root 请求。
2. 直接点击 **"Start Node (Root)"** 按钮。
3. 系统可能会弹窗请求授予 Root 权限，请允许。如果连接成功，节点即刻开始工作。

## 5. 云端 AI 调用示例

当节点注册成功后，VCP 主服务器上的 AI 就可以调用该手机的能力了。目前注册的核心工具包括：

- **`AndroidClick`**:
  - 参数: `x` (数字), `y` (数字)
  - 描述: 在屏幕的 (x, y) 坐标处模拟点击。
- **`AndroidScroll`**:
  - 参数: `direction` (字符串，例如 "up", "down")
  - 描述: 模拟滑动屏幕。
- **`AndroidShell`** (仅在 Root 模式下注册):
  - 参数: `command` (字符串)
  - 描述: 以 root 权限执行 shell 命令。

> **注意**: 这是一个基础骨架项目，你可以根据需求在 `BaseAccessibilityService.kt` 或 `RootDeviceController.kt` 中自由扩展更多的能力（例如截图回传、读取屏幕 UI 树等）。
