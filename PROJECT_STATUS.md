# 项目连续性与状态文档 (PROJECT_STATUS.md)

---

## 1. 项目定位与当前阶段 (Project Goal & Phase)
- **定位**：EdgeGesture 现代重构版（Fork 自 `helloklf/EdgeGesture`），专为现代 Android (Android 10 ~ 16 / SDK 26~36) 打造的轻量级无障碍手势导航与 iOS 风格小白条增强工具。
- **当前阶段**：**全量架构重构完成 & 签名与资源体系现代化加固**。
  - 核心功能（侧滑手势、小白条手势、触控反馈、前台窗口检测、黑名单等）已全面基于 100% 纯 Kotlin + Jetpack Compose + Material Design 3 Expressive (MD3E) + Jetpack DataStore 重建；
  - 彻底剥离 Shizuku 与全部 Shell 执行面，闭环解决全量历史安全缺陷；
  - 清理废弃布局、旧版 XML 动画及死资源，签名算法完成现代椭圆曲线（EC P-384 / SHA256withECDSA / PKCS12）与 APK 签名方案 V2+V3 升级。

---

## 2. 核心结构与约定 (Core Architecture & Conventions)

### 2.1 基础信息
- **Application ID**：`com.omarea.gesture.modern`（主包名 `com.omarea.gesture`）
- **Target / Compile SDK**：`36` (Android 16)，**Min SDK**：`26` (Android 8.0)
- **构建栈**：Gradle 9.6.0 + AGP 9.4.1 + Kotlin 2.3.21 + Jetpack Compose Compiler

### 2.2 核心目录规范
```
EdgeGesture/
├── app/
│   ├── keystore/
│   │   └── edgegesture_release_v2.jks     # 永久发布签名 (EC P-384, SHA256withECDSA, PKCS12)
│   ├── src/main/
│   │   ├── java/com/omarea/gesture/
│   │   │   ├── ModernGestureService.kt    # 统一无障碍服务主入口 (AccessibilityService)
│   │   │   ├── SettingsActivity.kt        # Jetpack Compose 主设置界面入口 (MD3E 4 Tab)
│   │   │   ├── StartActivity.kt           # 启动器入口，支持隐式跳转与桌面图标隐藏
│   │   │   ├── core/
│   │   │   │   ├── config/AppConfigRepository.kt # 基于 DataStore 的响应式配置中心
│   │   │   │   ├── dispatcher/ActionDispatcher.kt# 统一手势动作分发中枢
│   │   │   │   ├── haptics/HapticsManager.kt     # 线性马达高品质震感与硬件脉冲管理器
│   │   │   │   ├── model/Action.kt               # 手势动作枚举与编解码
│   │   │   │   ├── recents/RecentsTracker.kt     # 前台窗口与最近应用切换追踪器
│   │   │   │   └── state/AppRuntimeState.kt      # 全局运行时状态缓存 (黑名单、测试模式等)
│   │   │   ├── ui/
│   │   │   │   ├── gesture/ModernSideGestureBar.kt # 贴底式两侧边缘手势悬浮条
│   │   │   │   ├── whitebar/ModernWhiteBar.kt      # 底部小白条手势控制器 (0ms 瞬发/阻尼跟手)
│   │   │   │   ├── whitebar/ModernWhiteBarView.kt  # 小白条物理绘制 View (支持防烧屏与电量渐变)
│   │   │   │   └── settings/screens/               # Compose 4 大设置 Tab 屏幕
│   │   └── res/                                    # 纯净矢量资源、自适应图标与字符串
│   └── src/test/java/                             # 自动化单元测试 (ActionTest, RecentsTrackerTest)
├── .github/workflows/build.yml                     # 自动化构建与 GitHub Release 工作流
├── PROJECT_STATUS.md                               # 本项目连续性与状态主文档
├── REFACTOR_TRACKER.md                             # 渐进式重构历史工作表 (Phases 1~10)
└── HANDOVER.md                                     # 历史交接设计规格说明
```

### 2.3 核心设计与红线约定
1. **界面结构**：保持原版经典的 **4 Tab** 布局（基础设置、两侧边缘手势、底部小白条、其他设置）。
2. **手势定义**：**坚决不引入三段式手势**，手势重点聚焦于两侧侧滑与底部小白条的极致跟手体验。
3. **安全边界**：
   - 严禁引入任何 Shell 执行、Root 提权或隐蔽 Binder 通道；
   - 严禁组件非法暴露（除启动器与无障碍服务外全部保持 `exported="false"`）；
   - 杜绝任意文件备份与明文流量传输。
4. **签名安全**：正式签名采用椭圆曲线高强度密钥（`secp384r1`），并严格由 CI/CD 环境变量注入，严禁泄漏私钥文件。

---

## 3. 已完成里程碑与关键决策 (Milestones & Architectural Decisions)

| 里程碑 / 决策点 | 核心内容与技术选型 | 收益与解决痛点 |
| :--- | :--- | :--- |
| **纯 Kotlin 全量重构** | 彻底移除 34 个旧 Java 类与双栈配置分裂，统一收敛至 `ModernGestureService`、`AppConfigRepository` 与 `RecentsTracker` | 根除了静态 View/Context 泄露隐患，消除 DataStore 与 SharedPreferences 不一致导致的黑名单失效 Bug |
| **安全体系加固** | 1. 彻底删除 Shizuku 与全部 Shell (`KeepShell`, `RunShell`) 调用<br/>2. 移除 debug 签名静默回退<br/>3. 关闭 `allowBackup` 与 `usesCleartextTraffic`<br/>4. 收敛内部组件暴露，去除全局异常吞没循环 | 消除代码执行注入面与配置泄露隐患，通过 GitHub CodeQL 自动化安全审查 (0 alerts) |
| **签名算法升级** | 废弃旧版 2048-bit RSA，升级为 **384-bit EC (secp384r1) + SHA256withECDSA + PKCS12**，并启用 APK 签名方案 V2 + V3 (支持密钥轮换) | 显著增强抵抗算力破解的密码学强度，签名校验更快速，包体积更轻量 |
| **废弃资源全面净化** | 清除 13 个旧版 XML 布局、28 个旧补间动画 XML、50+ 旧版位图与重复 `xml-v24` 资源，收敛 `styles.xml` 与 `strings.xml` | 消除冗余代码与构建负担，Release APK 缩小并保持极致精简 |
| **0ms 瞬发与物理跟手** | 移除双击 280ms 等待，小白条实现 1:1 跟手阻尼微位移、0.90x 缩放与松手弹性回弹，触控热区与视觉大小彻底解耦 | 达到系统级导航条原生质感，彻底解决旧版热区卡死问题 |
| **触感震动双保险** | 结合系统原生触感常量（穿透系统拦截）与底层硬件单次脉冲（`createOneShot(ms, 255)`） | 彻底解决 Android 16 / ColorOS 严格拦截后台无属性震动问题 |
| **待机保活与异常自愈** | 接入 `specialUse` 前台服务通道，精简无障碍事件为 `typeWindowStateChanged`，灭屏暂停动画，根除 Binder 泄露 | 彻底杜绝长时间使用或休眠后服务异常闪退 (`binderDied`) |

---

## 4. 当前状态与待办 (Current Status & Next Steps)

### 4.1 当前状态
- **本地代码库**：干净整洁，单元测试全部通过 (`testDebugUnitTest` PASSED)，Release APK 成功生成并通过 `apksigner` V2/V3 校验。
- **CodeQL 状态**：GitHub CodeQL 代码扫描已接入，当前 **0 个待解决安全警报 (0 Alerts)**。
- **当前版本**：`versionCode = 20261130`, `versionName = "2026.11.30"`。

### 4.2 下一步待办与建议 (Next Steps)
1. **GitHub Secrets 凭据同步**：
   - 现地已生成全新的高强度 EC P-384 密钥库文件 `app/keystore/edgegesture_release_v2.jks`（别名 `edgegesture_modern`）；
   - 在向 GitHub 推送 Tag 前，需将该密钥库的 Base64 及密码配置至仓库的 GitHub Secrets (`KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`)，以确保云端 GitHub Actions 流畅构建出一致签名的 APK。
2. **多语言与无障碍体验深化**：
   - 当前字符串集中在中文环境，后续可引入标准英文本地化资源；
   - 进一步完善无障碍屏幕阅读器辅助标签。

---

## 5. 最近会话变更记录 (Session Log)

### 2026-11-30 会话变更
- **CodeQL 安全审查验证**：检查并确认 GitHub 仓库 Code Scanning Alerts 为 0，确认前期安全修复已全量闭环生效。
- **签名算法密码学升级**：
  - 成功生成 384-bit 椭圆曲线密钥对（EC P-384 / secp384r1，签名算法 `SHA256withECDSA`，PKCS12 存储类型）；
  - 更新 `app/build.gradle.kts` 签名配置，正式启用 APK Signature Scheme V2 与 V3，配置版本升至 `2026.11.30`；
  - 移除旧版 2048-bit RSA 密钥文件，更新 `key.properties`。
- **工程目录与资源大扫除**：
  - 清理全部 13 个无用旧版布局 XML (`enhanced_mode.xml` 等)；
  - 清理全部 28 个已废弃的 Activity 切换补间动画 XML；
  - 清理 50 余个废弃 drawable PNG/XML 及重复的 `xml-v24` 目录；
  - 重构净化 `styles.xml` 与 `strings.xml`。
- **构建与签名严谨闭环**：
  - 修复清理过程中的 Manifest 主题依赖，本地执行 Gradle `clean`、`testDebugUnitTest`、`assembleRelease` 100% 成功；
  - 通过 Android SDK `apksigner` 严格验证新 APK 的 V2/V3 签名机制及 EC 证书指纹。
- **项目连续性文档产出**：
  - 整合 `REFACTOR_TRACKER.md` 与 `HANDOVER.md`，全新生成规范的 `PROJECT_STATUS.md`。
