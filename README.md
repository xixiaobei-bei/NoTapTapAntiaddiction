# NoTapTapAntiaddiction

一个 LSPosed/Xposed 模块，用于绕过 TapTap 防沉迷系统的时间限制。

本模块不绑定特定游戏，只要目标 App 使用了 Tap SDK 的防沉迷组件即可生效。

## 原理

本模块通过 Hook Tap SDK 的防沉迷相关类，在三个层面进行干预：

### Hook 1：修改剩余时间

- **目标类**：`com.tapsdk.antiaddiction.AntiAddictionImpl$9`
- **目标方法**：`onNext(TwoTuple)`
- **原理**：Tap SDK 会通过 `TwoTuple` 传递一个 `CheckPlayResult` 对象，其中的 `remainTime` 字段表示剩余游戏时长（秒）。本模块在方法执行前读取该字段，若剩余时间 ≤ 0，则强制修改为 3600 秒。

### Hook 2：替换警告码

- **目标类**：`com.tapsdk.antiaddiction.AntiAddictionImpl`
- **目标方法**：`notifyAntiAddictionMessage(int, Map)`
- **原理**：当防沉迷触发时，Tap SDK 会调用此方法发送错误码。其中 `0x406`（十进制 1030）表示"防沉迷限制"。本模块将该码替换为 `0x1f4`（十进制 500，表示普通成功/正常状态），从而阻止防沉迷警告弹窗。

### Hook 3：强制返回有效剩余时间

- **目标类**：`com.tapsdk.antiaddiction.entities.CheckPlayResult`
- **目标方法**：`getRemainTime()`
- **原理**：作为双保险，直接 Hook `getRemainTime()` 的返回值。当返回值 ≤ 0 时，强制返回 3600。

## 安装

1. 编译生成 APK 并安装到设备
2. 在 LSPosed 管理器中启用本模块
3. 在模块作用域中勾选需要使用 Tap SDK 的游戏（可多选）
4. 重启手机
5. 启动游戏，**先完成实名认证**，防沉迷绕过才能生效

## 自定义

- **保护时间**：修改 `MainHook.java` 中的 `PROTECTED_VAL` 常量（默认 3600 秒）

## 日志

通过以下 adb 命令查看模块日志：

```bash
adb logcat | findstr "NoTapTap"
```

## 依赖

- Xposed API 82（compileOnly）
- minSdk 24
- 仅支持 LSPosed / Xposed 环境