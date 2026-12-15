# GalgameBox 35 FPS 上限（Winlator）

本分支按用户要求，把 Winlator 侧可控制的帧率限制在 35 FPS。**这不是全部 Windows 渲染路径的完整上限**，覆盖范围见下。

## 实现

- 新增 `com.winlator.core.FrameRateCap`：目标 35 FPS；显式的更低值（24、30）保留，缺失、空、0、非法、负数和高于 35 的值解析为 35。
- DXVK：生成的 `dxvk.conf` 始终写入 `dxgi.maxFrameRate` 与 `d3d9.maxFrameRate`，值为上述有效上限。正常路径不再设置 `DXVK_FRAME_RATE` 环境变量；仅当 `dxvk.conf` 写入失败时用它作为旧版 DXVK 的回退。DXVK 3.x 不再识别该环境变量，正常路径仍依赖配置文件。
- Vortek：`VortekRendererComponent.Options.maxFramerate` 默认 35，实际值经 `FrameRateCap.effective` 限制。Vortek 原生侧在 `maxFramerate > 0` 时会把 present mode 强制为 FIFO，因此该上限会覆盖/Vortek 对话框里的 IMMEDIATE/MAILBOX 选择。这是当前 Vortek 实现的限制，不是 UI 保存选项的完整语义。
- 帧率选择器：保留 24、30、35 三档；移除了“0 不限制”、60、120。读取旧配置的 0/60/120 时，对话框按 35 显示并在确认后保存为 35。

## 实测（小米平板 7S Pro / 玄戒 O1 / 3200×2136）

- 系统层面的 `cmd game set --fps 35` 试过，但本机显示模式只有 30/48/50/60/90/120/144 Hz，没有 35 Hz；GameManager 的设置实际表现为按刷新率量化且不稳定（例如目标 35/36 时约 30，目标 45 时仍到 120）。因此没有把它作为 35 FPS 上限方案。
- 《牛顿与苹果树》（CatSystem2，`cs2.exe`）：使用强制 `graphicsDriver=vortek`、`dxwrapper=dxvk` 启动，并通过外部启动的 `envVars` 注入 `DXVK_HUD=fps`；标题画面 DXVK HUD 显示 **FPS 35.0**。改动前该游戏在 Winlator 下约 60 FPS。这是 DXVK 路径的实测证据。
- 《RewriteHF》：同样的 DXVK HUD 能显示，但该游戏本身只有约 19.7 FPS（低于上限，不能作为 35 FPS 上限的证明）。
- 《Fate stay night REMASTERED》：强制 Vortek+DXVK 启动后读到的 Android SurfaceView BLAST 图层仍约 60 FPS；该游戏不显示 DXVK HUD，渲染 API 未确认，无法据此判断“游戏实际提交帧率”。Vortek 非 DXVK 路径的 35 上限仍未在设备上独立验证。
- 帧率上限与画面刷新率不是一一对应：45 FPS 等非显示刷新率整除的帧率会靠丢帧实现，帧间隔不均匀，长期平均值受 35 目标控制。

## 覆盖边界

- 已实测覆盖：DXVK 的 D3D9 路径（《牛顿与苹果树》，DXVK HUD 35.0 FPS）。DXVK 的 `dxgi.maxFrameRate` / `d3d9.maxFrameRate` 生成逻辑同时用于其他 DXVK 支持的 D3D 版本，但本机没有逐版本验证。
- 已接入但未在设备上独立验证：Vortek 的 `maxFramerate` 上限（使用 Vortek 的 Vulkan 呈现，可能影响 Vortek 上的 Zink/OpenGL 和新版本 API）。《Fate stay night REMASTERED》的 Android SurfaceView BLAST 图层仍读到约 60 FPS，而其渲染 API 未确认，不能据此判断 Vortek 内的游戏提交帧率。
- 未覆盖：WineD3D/OpenGL 在 Turnip、VirGL、Gladio 等非 Vortek 驱动上的路径；CNC DDraw/GDI；D3D12/VKD3D 在非 Vortek 驱动上的路径；D7VK/D8VK 未单独配置；驱动自带的软件呈现等。
- Adreno 手机会默认使用 Turnip+Zink，不会经过 Vortek 的 WSI 上限；DXVK 游戏仍受 `dxvk.conf` 限制，但 OpenGL/DDraw 等不保证。要在所有手机/所有游戏上强制 35，需要继续给这些路径或宿主补上限，不能仅靠本分支。

## 测试

- `:app:testDebugUnitTest --tests com.winlator.core.FrameRateCapTest` 通过。
- 最终 Release 构建见构建日志；测试包为 `builds/galgamebox-winlator-20261215-173050.apk`。
