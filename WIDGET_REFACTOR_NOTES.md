# 桌面小组件重构：文件改动与更新文档

> 生成日期：2026-12-05
> 对应提交：`f58ea12`（基于 `v1.6.2` / `3dd93a8`）
> 状态：**已 fast-forward 合并到本地 `main`，未推送**；改动文件 12 个（+896 / −325）

---

## 1. 总览

本次改动把桌面小组件从「按尺寸各凑一套布局」收敛为 **Header / Hero / Breakdown 固定语义槽位 + 响应式参数**，并同步处理了金额格式化正确性、系统大字抗压、双语规范与冷启动性能。5 个尺寸（2×2、4×1、4×2、4×3、4×4）均已逐轮真机截图确认定型。

关键结果：
- 4×1 底行严格底边对齐、右上角操作区收拢、明细改单字紧凑标签
- 4×2 左右分栏底边对齐，托盘固定 112dp（压测确认 `¥123457` 放得下，无需加宽）
- 4×3 比例保持；4×4 通过随高度连续放大的字阶与封顶的托盘参数消除"大白板"
- 大额显示改为**向下截断**，避免向用户虚报额度；万级以上可选千分位分组
- 小组件全部文案收敛到双语 `strings.xml`，遵循 `WidgetLabelMode`
- 临时诊断/压测代码（`WidgetTiming`、`DebugMock`）**已全部删除**

---

## 2. 文件改动清单

| 文件 | 改动 | 原因 / 影响 |
| :--- | :--- | :--- |
| `app/src/main/java/com/example/deepseekwidget/DeepSeekWidgetApp.kt` | `onCreate` 中通知渠道创建与 WorkManager 调度改为 `startupScope.launch`（`SupervisorJob + Dispatchers.IO`），各自 `runCatching` | 冷启动时 `LocaleHelper.localizedContext` 会同步触发 `MasterKey` + `EncryptedSharedPreferences` 初始化（Keystore/TEE 可达数百 ms），原先阻塞主线程与小组件点击广播分发。行为不变：仍为纯手动同步，不发起网络请求 |
| `app/src/main/java/com/example/deepseekwidget/ui/ToggleMaskAction.kt` | `LinenHaptics.perform(TICK)` 从 `onAction` 开头移到 `DeepSeekBalanceWidget().update()` 之后 | 触感链路含加密存储读取、`Settings.System` 查询与 Vibrator binder 调用，不应挡住明文余额显示。状态原子写入与 5 秒自动遮罩逻辑未变 |
| `app/src/main/java/com/example/deepseekwidget/ui/DeepSeekBalanceWidget.kt`（+967 / −295，主要改动） | 重写为槽位化布局：新增 `HeaderBar` / `BrandRow` / `HeroBlock` / `MaskButton` / `BreakdownTrayRow` / `BreakdownTrayColumn`；删除重复的 `更新于 xx:xx` 与通栏分割线；统一阅读顺序与操作热区；4×1 改「顶行 + 弹性 Spacer + 底行 `Alignment.Bottom`」；4×2 左右分栏底边对齐；Expanded 用 `Box(defaultWeight + padding-bottom)` 做光学上移；托盘参数按 `tallBoost` 放大并封顶（`trayBoost ≤ 10`）；新增大额缩写/千分位/紧凑标签接入；文案改由 `LocalLabelContext` 读取 `strings.xml` | 统一信息架构与响应式适配，消除跨尺寸操作位漂移、顶栏溢出、底部留白与 4×4 白板；金额防溢出；符合双语规范 |
| `app/src/main/java/com/example/deepseekwidget/ui/model/AmountFormatter.kt`（新增） | 纯 Kotlin 格式化器：`formatBreakdown`（阈值 10000）、`formatCompact`（阈值 1000）、`withGrouping`（千分位）。统一 `BigDecimal(raw).setScale(0, RoundingMode.DOWN).toPlainString()` | 财务/额度类数据不得向上虚报：`9876.54 → 9876`（原 `roundToLong` 会得 9877）。`BigDecimal` 避免二进制浮点末位误差；主余额不缩写，保持精确 |
| `app/src/test/java/com/example/deepseekwidget/AmountFormatterTest.kt`（新增） | 14 个单测：阈值边界、向下截断、负数向零、占位符/遮罩原样、千分位分组 | 覆盖金额正确性的全部路径 |
| `app/src/main/java/com/example/deepseekwidget/ui/render/BalanceTypographyRenderer.kt` | 新增 `internal const val MAX_WIDGET_FONT_SCALE = 1.1f`；`scaledDensity` 钳制为 `min(scaledDensity, density × 1.1)` | Glance `Text` 的 `clampedSp` 只覆盖文本；位图金额走 `scaledDensity`，必须单独钳制，否则 1.3× 系统字号会把窄尺寸撑破。代码注释标明这是为不崩版做的有意取舍 |
| `app/src/main/res/drawable/widget_tray_bg.xml` | 去掉 1dp `<stroke>`，仅保留填充与 12dp 圆角 | 外层圆角卡片 + 内层描边形成"套娃分割"，去描边后靠色阶差分组 |
| `app/src/main/res/values/colors.xml` | `widget_tray_bg` `#F6F8FB → #F4F6FA`；删除 `widget_tray_border` | 拉开浅色内外层次；描边色已无引用 |
| `app/src/main/res/values-night/colors.xml` | `widget_tray_bg` `#11141B → #0D0F14`；删除 `widget_tray_border` | 夜间外层 `#171A23`、内层更暗，保持"内槽下沉"语义一致 |
| `app/src/main/res/values/strings.xml` | 新增 12 条小组件专用文案（EN） | 标签、紧凑标签、状态角标、无障碍描述全部入资源文件 |
| `app/src/main/res/values-zh/strings.xml` | 对应 12 条中文文案 | 按 `WidgetLabelMode` 选择 EN / ZH 上下文读取 |
| `app/src/main/res/xml/deepseek_widget_info.xml` | `maxResizeHeight` `512dp → 260dp`（`minWidth` / `targetCell` 未动） | 抑制 4×4/4×5 过度拉伸。注意该属性仅 API 31+ 生效且部分 launcher 不遵守，因此布局侧另有封顶兜底 |

> `SecureKeyStore.kt`、`DeepSeekWidgetReceiver.kt` 曾因临时插桩被修改，插桩删除后已回到原始内容，**不在最终提交中**。

---

## 3. 关键参数与设计决策

### 3.1 槽位与断点（仍为 `SizeMode.Exact`）

| 槽位 | 内容 | 跨尺寸约定 |
| :--- | :--- | :--- |
| Header | 左 `● DEEPSEEK` + 状态角标；右 `[时间] [👁] [↻]` | 操作热区恒在右上角；窄宽度隐藏圆点、时间移至 Hero 标签行右侧 |
| Hero | 可用余额标签 + 主金额位图 | 统一「标签在上、金额在下」；4×1 省略标签 |
| Breakdown | 赠送 / 充值次级圆角容器 | 去描边，靠色阶差分组；中间 1dp 竖/横分割线同色 `widget_tray_divider` |

断点：`height < 100dp` 为 Compact；`100–200dp` 为 Medium；`≥ 200dp` 为 Expanded；`width < 180dp` 视为窄宽度。

### 3.2 Expanded 字阶与托盘封顶

```kotlin
tallBoost = ((height - 200) / 50 * 10).coerceIn(0f, 40f)   // 每 50dp +10sp
trayBoost = tallBoost.coerceAtMost(10f)                     // 托盘参数封顶
trayVerticalPadding = 14 + trayBoost * 0.4                  // 4×3 ≈14.8dp / 4×4 =18dp
trayDividerHeight   = 36 + trayBoost * 0.6                  // 4×3 ≈37dp   / 4×4 =42dp
heroBiasDp          = 12 + trayBoost * 0.6                  // 作为 Hero 容器底部内边距，光学上移
baseSizeSp          = 50 + tallBoost                        // 4×3 50sp / 4×4 60sp
```

4×3（≤200dp）完全不受 `tallBoost` 影响，保留此前已确认的比例。

### 3.3 金额规则

| 场景 | 阈值 | 行为 |
| :--- | :--- | :--- |
| 主余额（所有尺寸） | — | 不缩写，渲染器自动降级字号（下限 11sp）保证不截断 |
| 明细托盘 | ≥ 10000 | 向下截断取整（`9876.54` 低于阈值保留原值；`12345.67 → 12345`） |
| 4×1 内联明细 | ≥ 1000 | 向下截断取整（`1234.56 → 1234`）；紧凑单字标签 |
| 千分位 | 4×2 / 4×3 / 4×4 | `12345.67 → 12,345.67`；2×2 与 4×1 保持无逗号 |
| fontScale | 全局上限 1.1 | 标签 `clampedSp`，位图 `scaledDensity` 封顶 |

---

## 4. 验证

```powershell
$env:JAVA_HOME="D:\Software\Tool\AndroidStudio\jbr"
.\gradlew.bat testDebugUnitTest assembleDebug assembleRelease --no-daemon
```
- 结果：**BUILD SUCCESSFUL**
- 单测：**10 套件 / 48 用例，0 失败 / 0 错误 / 0 跳过**
- 编译警告：无新增（仅既有的 `scaledDensity` 弃用已在代码中 `@Suppress`，以及 Compose/R8 的既存提示）
- 真机：2×2 / 4×1 / 4×2 / 4×3 / 4×4 逐轮截图确认；含 `¥12,345.67`、`¥123,456.78`、`¥9,876.54` 大额压测与遮罩态检查

**不变量核对**：Zero-Plaintext（API Key 仅 `SecureKeyStore`）、手动优先同步、后台省电退避、品牌蓝令牌分离（`cobalt` / `cobaltFill`）、低余额/触感红线、120Hz 滚动性能约束——均未改动或破坏。

---

## 5. 发布与下载站

- 局域网下载站：`http://10.33.3.248:8000/`（脚本/源码在 `D:\DesktopFolder\Code\lan-dl\`，不在任何 git 仓库内）
- 最新包（与 `main` 的 `f58ea12` 一致）：
  - `deepseek-widget-debug-20261205-154741.apk`（22.96 MB，包名 `com.example.deepseekwidget.debug` + debug 签名，可与正式版并存）
  - `deepseek-widget-release-20261205-154741.apk`（2.89 MB，正式签名）
- 发布命令：
  ```powershell
  cd D:\DesktopFolder\Code\lan-dl
  .\publish.ps1 -Variant both -Note "说明"
  ```

---

## 6. 未完成 / 待决策事项

1. **点击小组件延迟数秒（根因未定位）**
   - 已核实的字节码证据：Glance 1.1.1 `SessionManagerImpl$scope$1.startSession()` 无条件调用 `enqueueDelayedWorker()`，即每次 `update()` 都会 `WorkManager.enqueueUniqueWork("sessionWorkerKeepEnabled", OneTimeWorkRequest(SessionWorker).setInitialDelay(...))`；本项目 `BalanceSyncWorker` / `initBackgroundSync` 共用同一 WorkManager。
   - 冷启动链：广播唤醒 → `updateAppWidgetState` → `update()` → 会话启动/WorkManager 入队 → 组合 → 字体/3 张位图 → RemoteViews 投递。
   - **量化工具 `WidgetTiming` 已按用户要求删除**；若要继续定位需重新插桩或采用其他手段。

2. **推送远端**：本地 `main` 为 `ahead 1`，**未执行 `git push`**。推送会触发 `.github/workflows/android.yml`，构建并发布/更新 GitHub Release `latest`（滚动版），不会覆盖 `v1.6.2`。

3. **正式发版准备**：若要发版，需先同步 `app/build.gradle.kts` 的 `versionCode` / `versionName` 与 `CHANGELOG.md` 的 `## [vX.Y.Z] - YYYY-MM-DD` 标题，再推 `main` 与 `vX.Y.Z` 标签。

4. **深色模式与网络异常 / API Key 报错态压测**：本轮只完成了浅色常规态；异常态目前仅有 `ERR` 角标与 `HAS_ERROR` 标志，缺少面向用户的可读文案（功能缺口）。

5. **可选后续**：`SizeMode.Responsive` 三档、眼睛/刷新热区扩至 36dp（RemoteViews 无法重叠点击区，padding 会占横向宽度，窄尺寸不宜做）、Adaptive Slot（占比条 / 距上次变动额，需扩展 `BalanceCache`）。

---

## 7. 回滚

如需撤销本次合并（本地 main）：
```powershell
cd D:\DesktopFolder\Code\DeepSeek-Balance-Widget-Android
git revert f58ea12        # 推荐：生成反向提交，不改写历史
```
`dev/2026-12-05` worktree 与 main 处于同一提交且工作区干净，可继续作为后续开发分支使用。
