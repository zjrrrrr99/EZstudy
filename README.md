# EZstudy · 期末刷题 + 作业管理

纯本地（无服务器）的私人题库 App：拍照/文档导入题库、分学科分章节刷题、错题本、作业截止提醒。

- **包名**：`com.tcnzhou.ezstudy`
- **应用名**：EZstudy
- **当前状态**：P0 骨架完成，等待验收（详见 [进度台账](docs/04-进度台账.md)）

## 快速开始

**用 Android Studio**

1. 启动 Android Studio → Open → 选 `<workspace>\EZstudy`（选到有 `settings.gradle.kts` 的那一层）
2. 等右下角 Gradle Sync 完成
3. 设备下拉框选 `Medium_Phone`，点绿色 ▶ Run 'app'

**命令行**

```powershell
cd <workspace>\EZstudy
.\gradlew.bat :app:assembleDebug
# 产物：app\build\outputs\apk\debug\app-debug.apk
```

## 界面预览（P0 骨架，模拟器实拍）

| 刷题 | 题库 | 作业 | 我的 |
|---|---|---|---|
| ![刷题](docs/screenshots/p0-1-practice.png) | ![题库](docs/screenshots/p0-2-bank.png) | ![作业](docs/screenshots/p0-3-homework.png) | ![我的](docs/screenshots/p0-4-profile.png) |

| AI 接入设置 | 杀进程重启后 Key 仍在 | 深色模式 |
|---|---|---|
| ![设置](docs/screenshots/p0-5-ai-settings.png) | ![持久化](docs/screenshots/p0-7-ai-persist.png) | ![深色](docs/screenshots/p0-8-dark.png) |

## 文档索引

| 文档 | 内容 |
|---|---|
| [01 需求规格](docs/01-需求规格.md) | 已锁定的功能范围、14 条决策记录、明确不做的事 |
| [02 技术方案](docs/02-技术方案.md) | 架构、数据模型、导入流水线、判分规则、提醒链路、风险对策 |
| [03 路线图与验收](docs/03-路线图与验收.md) | P0–P6 每阶段交付物 + 验收清单 + 中断恢复约定 |
| [04 进度台账](docs/04-进度台账.md) | **中断后先看这个**：当前进度、下一步、环境备忘 |
| [05 测试素材分析](docs/05-测试素材分析.md) | 真实题库素材的结构、三种排版、解析难点、对导入模块的要求 |
| [06 视觉规范](docs/06-视觉规范.md) | 色板、语义色、字号阶梯、间距刻度、组件清单、改视觉的流程 |

## 环境

| 项 | 值 |
|---|---|
| Android Studio | 262（`<Android Studio 安装目录>`） |
| SDK | `%LOCALAPPDATA%\Android\Sdk`，platform `android-37`，build-tools 36.0.0 |
| 模拟器 | `Medium_Phone`（API 37.2）、`Medium_Phone_API_37.0` |
| 构建 | AGP 9.5.0 / Kotlin 2.2.10 / Compose BOM 2026.02.01 / Gradle 9.6 |
| 兼容 | minSdk 24 / targetSdk 37 |

## 开发铁律

1. **每阶段结束必须更新 `docs/04-进度台账.md`**，否则该阶段视为未完成。
2. **每阶段必须能编译出 APK** 才算交付；编译不过就是没做完。
3. 不引入服务器，不上传任何用户数据；AI Key 只存在本机、只用于用户主动触发的操作。
4. 每阶段交付前先自检一遍 [03 的验收清单](docs/03-路线图与验收.md)，别把返工成本转给验收人。

## 目录结构

```
EZstudy/
├─ app/src/main/java/com/tcnzhou/ezstudy/
│  ├─ MainActivity.kt              入口
│  ├─ data/                        数据层（prefs / local / remote / import / backup）
│  └─ ui/                          界面层（nav / practice / bank / homework / profile / settings / theme）
├─ app/src/main/res/               图标、字符串、主题 XML
├─ docs/                           项目文档（本目录）
└─ gradle/libs.versions.toml       依赖版本集中管理
```
