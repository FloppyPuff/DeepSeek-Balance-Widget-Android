<div align="center">

<h1>DeepSeek Balance</h1>

<p><strong>轻量、安全、120Hz 丝滑的 DeepSeek API 余额监控 Android 应用与桌面小组件</strong></p>
<p>直连官方 API · 硬件级密钥加密 · 隐私一键遮罩 · 约 2.91 MB 极简包体</p>

<p>
  <a href="https://github.com/FloppyPuff/DeepSeek-Balance-Widget-Android/releases/latest">
    <img src="https://img.shields.io/github/v/release/FloppyPuff/DeepSeek-Balance-Widget-Android?label=Release&color=3B5BFD&style=flat-square" alt="Latest Release" />
  </a>
  <a href="LICENSE">
    <img src="https://img.shields.io/badge/License-Apache--2.0-059669?style=flat-square" alt="Apache-2.0 License" />
  </a>
  <img src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-1F2937?style=flat-square" alt="Android 8.0+" />
  <img src="https://img.shields.io/badge/APK-~2.89%20MB%20(R8)-3B5BFD?style=flat-square" alt="Release APK Size" />
</p>

<p>
  <strong>简体中文</strong> · <a href="README_EN.md">English</a> · <a href="https://github.com/FloppyPuff/DeepSeek-Balance-Widget-Android/releases/latest">下载最新 APK</a> · <a href="https://floppypuff.github.io/DeepSeek-Balance-Widget-Android/">1:1 在线展示与宣传图工坊</a>
</p>

</div>

> [!NOTE]
> **非官方开源声明**：本项目为第三方独立开源个人工具，仅供开发者个人监控自持 DeepSeek API 额度使用，与 DeepSeek（杭州深度求索人工智能基础技术研究有限公司）无任何官方关联或背书。

---

## 核心特性

### 1. 多网格桌面小组件 & 自适应位图排版
- **全尺寸桌面网格适配**：完整支持 `2×1`、`3×1`、`4×1`、`2×2`、`3×2`、`2×4`、`3×4`、`4×4` 等主流 Android 启动器尺寸。
- **可变字体引擎渲染**：通过 Canvas + `Space Grotesk` 可变字体（整数 `SemiBold 600` / 小数 `Medium 500`）自适应缩放绘制，在 `2×1` 低矮空间杜绝腰斩裁切，切换显示/隐藏状态实现**零位移**。
- **明细拆解内槽**：在 `2×2` 及纵向画幅下结构化展示总可用余额、**赠送额度（Granted）** 与 **充值余额（Top-up）**，支持多币种（`CNY ¥` / `USD $`，自动优先展示有余额币种）。
- **`3×2 / 4×2` 宽幅双列布局**：左右两列占满卡片高度，主余额垂直居中、明细灰块纵向拉满，富余高度分配到行间；`4×2` 独立采用「标签左 · 金额右」两行式与更宽托盘，消除横向拉宽后的中部空洞。

### 2. 公共场合隐私保护（`¥••••`）
- **一键零位移脱敏**：开启「隐藏小组件金额」后，桌面小组件与伴生 App 同步显示中性几何圆点（`¥••••`）。
- **轻触 5 秒临时预览**：在桌面直接点击小组件余额或小眼睛区域，即可临时展示真实金额 **5 秒** 后自动隐去（再次点击立即恢复打码），全程屏蔽系统按压灰色块。

### 3. 下拉控制中心快捷图块（Quick Settings Tile）
- 注册系统级快捷开关 `DeepSeekTileService`，从系统通知栏下拉即可在磁贴副标查看实时余额（或脱敏 `¥••••`），轻触直接触发后台静默刷新。

### 4. Linen Cobalt 伴生应用（120Hz 丝滑调优）
- **双 Tab 滑动架构**：`余额 / 设置` 支持整页左右滑动与底部悬浮胶囊实时拖拽联动，内嵌 `2×2 ↔ 2×1` 同源小组件动态预览卡、专属独立 Key 创建指引与 DeepSeek 开放平台快捷直链。
- **完整中英双语 & 日夜双模式**：支持 `跟随系统 / 中文 / English` 应用语言切换（联动 Android 13+ 系统应用语言 `locales_config.xml`），以及独立「小组件标签（`跟随应用 / 中文 / English`）」；浅色（Linen）与暗夜（Obsidian Graphite）随系统或手动无缝切换。
- **低余额预警 & 分级触感**：提供 `2 / 5 / 10 / 20 / 50` 快捷警戒线及任意自定义金额输入；跌破阈值即亮红灯提示，低余额系统通知内置 **24 小时同金额去重**防打扰；内置 `LinenHaptics` 分级震动反馈（支持一键开关）并响应系统“减弱动态效果”无障碍设置。
- **应用内更新**：自动/手动检查 GitHub Releases（启动自动检查带 24 小时冷却），发现新版可直接在弹窗内后台下载 APK 并通过 `FileProvider` 调起系统安装器。
- **刷新反馈与滚动触感**：下拉时顶部胶囊按拉动进度画环、松手展开为「同步中…」、完成收束为对勾/叹号；同步完成时卡片叠加一次斜向扫光与轻微回弹；滚动撞到顶部/底部各一次轻触感，列表行、检查更新、移除密钥等可点击元素统一震动反馈。

---

## 安全与低功耗架构

| 维度 | 实现机制 |
| :--- | :--- |
| **Zero-Plaintext 凭据存储** | API Key 仅保存于本机 Android KeyStore 硬件根加密的 `EncryptedSharedPreferences`（`AES-256-GCM`），**绝不**写入 Glance 明文 DataStore 或余额缓存。 |
| **直连官方接口** | 本地仅请求 `https://api.deepseek.com/user/balance`，无任何第三方代理或中转服务器；支持安全擦除密钥与缓存。 |
| **手动优先 · 零无谓唤醒** | 后台同步周期提供 `手动（默认）/ 15m / 30m / 1h / 2h` 五档。默认纯手动模式下取消一切 WorkManager 周期任务、`updatePeriodMillis` 定时广播及亮屏同步。 |
| **后台调度保护** | 开启自动同步后启用低电量保护（`RequiresBatteryNotLow`）、自适应弹性窗口、15 分钟指数退避重试、15 秒广播突发去重与省电模式跳过；无活跃桌面小组件时自动注销后台任务。 |
| **极致瘦身** | 共享低驻留 `OkHttpClient` 连接池（空闲 60 秒回收），开启 R8 全量混淆与资源压缩后 Release APK 仅约 **2.91 MB**。 |

---

## 技术栈与本地构建

- **语言与构建**：Kotlin `2.4.10` · AGP `9.1.1` · `minSdk 26` / `targetSdk 37` · R8 Shrinking
- **界面与组件**：Jetpack Compose (BOM `2026.09.00`) · Material 3 · Jetpack Glance `1.1.1`
- **后台与存储**：WorkManager `2.10.1` · AndroidX Security Crypto `1.1.0-alpha06` · DataStore `1.1.3`
- **网络与序列化**：OkHttp `4.12.0` · Kotlin Coroutines `1.10.1` · Kotlinx Serialization `1.8.0`

```bash
# 运行全部单元测试（12 个套件 / 63 项测试）
./gradlew testDebugUnitTest

# 真机 UI 冒烟测试（需连接设备，3 项）
./gradlew connectedDebugAndroidTest

# 构建 R8 压缩后的 Release APK
./gradlew assembleRelease
```

> Windows 环境下推荐使用 Android Studio JBR 21 执行：`.\gradlew.bat testDebugUnitTest assembleRelease --no-daemon`。产物位于 `app/build/outputs/apk/release/app-release.apk`。

---

## 在线交互展示与宣传图工坊

已开启 GitHub Pages，可直接在线访问：**[点击打开 1:1 交互展示与宣传图工坊](https://floppypuff.github.io/DeepSeek-Balance-Widget-Android/)**（源码位于 [docs/index.html](docs/index.html)，无需后端，本地浏览器亦可直接打开）：
- 实时切换 **浅色 Linen / 暗夜 Obsidian**、**状态（正常 / 脱敏 `¥••••` / 低余额 / 未配置）**、**中文 / English** 与 **`¥ CNY / $ USD`**；
- 一键导出 **2×~3× 超清 PNG**：伴生 App（`余额 / 设置` 双页）、全网格小组件与 Quick Settings Tile 矩阵，以及适配 X（Twitter）的 `16:9` 首发海报与双屏对比图。

---

## 开源与致谢

- **GitHub 仓库**：[FloppyPuff/DeepSeek-Balance-Widget-Android](https://github.com/FloppyPuff/DeepSeek-Balance-Widget-Android)
- **开源协议**：[Apache License 2.0](LICENSE)
- **字体资源**：[Space Grotesk](https://github.com/floriankarsten/space-grotesk)（基于 SIL Open Font License 1.1）
