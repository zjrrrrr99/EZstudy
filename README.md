# EZstudy · 期末刷题 + 作业管理

纯本地（无服务器、无账号）的私人题库 App：导题、分学科分章节刷题、错题本、做题历史，加上作业截止管理。数据全部存在手机本地（Room + SQLite），AI 功能可选，Key 只存在本机。

- **包名**：`com.tcnzhou.ezstudy`
- **版本**：1.0.0
- **状态**：P0–P6 已完成，自用 debug 签名包已产出（见文末「构建」）
- **最低系统**：Android 7.0（minSdk 24），targetSdk 37

## 功能

### 刷题

- 多学科、多章节，题号按章节自动从 1 排起；删题后自动补齐
- 六种题型：单选 / 多选 / 判断 / 填空 / 简答 / 计算
- **刷题模式**：选完提交立刻判对错并展开解析
- **背题模式**：题干、答案、解析一次全展开，可左右翻题
- 随机 / 顺序、按题量或全部
- 总览弹窗，点题号直接跳题；上一题 / 下一题
- 每题可**存疑**（仅本次做题有效）、**收藏**、**写笔记**（每题一条纯文本）
- 错题自动进错题本，连续答对 3 次自动移出
- 做题历史：按题统计（做对几次、做错几次、正确率）和按次记录两种视角

### 导入题库

| 通道 | 说明 |
|---|---|
| 文本 / Word | 题号开头、选项 A–D、`✅ 答案：X`、解析全部自动切题；一行两个选项也能切 |
| 图片 OCR | ML Kit 中文离线识别（不联网、免费），最多 5 张拼接后切题 |
| AI 视觉识别 | 填自己的 OpenAI 兼容地址 + Key，公式/图表/手写也能拆（可选） |
| 两版配对 | 一份有答案一份没答案，按题干相似度自动把答案补上 |

- 残缺题目**不进题库**，自动进**草稿箱**，补全后手动转正
- 导入前有预览，可整批撤销
- 水印、页码自动过滤

### 作业管理

- 记平台、课程、作业名、截止时间
- 截止时间四种填法：选日期、选时间、快捷（今晚/24h/3天）、"还有 N 小时"
- 列表实时倒计时，按紧急程度分级着色
- **长按卡片**：写日历 / 编辑 / 删除（删除有二次确认）
- 一键「写日历」把截止时间写进系统日历，由日历 App 提醒（不依赖后台存活）
- 标记完成 / 撤销完成

### 备份

- **题库包**（`.ezq`）：一个学科打包发给朋友，导入后作为新学科追加
- **完整备份**（`.ezb`）：题库 + 进度 + 笔记 + 作业，恢复时覆盖全部数据
- 两种包都**不含 AI Key**

## 界面预览

| 刷题（判分） | 题库 |
|---|---|
| ![刷题](docs/screenshots/p14-4-judged.png) | ![题库](docs/screenshots/c1-bank.png) |

| 作业 | 我的 |
|---|---|
| ![作业](docs/screenshots/p11-1-homework.png) | ![我的](docs/screenshots/p15-1-profile.png) |

## 文档

| 文档 | 内容 |
|---|---|
| [01 需求规格](docs/01-需求规格.md) | 功能范围、决策记录（D-01…D-23）、明确不做的事 |
| [02 技术方案](docs/02-技术方案.md) | 架构、数据模型、导入流水线、判分规则、提醒链路、风险对策 |
| [03 路线图与验收](docs/03-路线图与验收.md) | P0–P6 每阶段交付物与验收清单 |
| [04 进度台账](docs/04-进度台账.md) | 当前进度、下一步、环境备忘、踩过的坑 |
| [05 测试素材分析](docs/05-测试素材分析.md) | 真实题库素材的结构、排版、解析难点 |
| [06 视觉规范](docs/06-视觉规范.md) | 色板、语义色、字号阶梯、间距刻度、组件清单 |

## 技术栈

| 项 | 值 |
|---|---|
| 语言 / UI | Kotlin 2.2.10 · Jetpack Compose (Material 3) |
| 构建 | AGP 9.5.0 · Gradle 9.6 · Compose BOM 2026.02.01 |
| 本地存储 | Room 2.8.5（手工迁移 v1→v5，schema 导出在 `app/schemas/`） |
| OCR | ML Kit 中文文字识别（bundled，离线） |
| AI | OpenAI 兼容 `/chat/completions`（`image_url`），Key 存本机 SharedPreferences |
| 导航 | 手写路由（`Destination` + `NavState`），未用 Navigation Compose |
| 依赖注入 | 手工 `EzRepository(context)`，无 Hilt/Koin |
| 网络 | 只有 AI 识别用 HTTP；其余全部离线 |

## 构建

**Android Studio**：Open → 选 `EZstudy`（有 `settings.gradle.kts` 那一层）→ 等 Sync → Run。

**命令行**：

```powershell
.\gradlew.bat :app:assembleDebug      # 调试包
.\gradlew.bat :app:assembleRelease    # 自用发布包（debug keystore 签名）
```

> `local.properties` 不入库，Android Studio 会自动生成；命令行构建需要 `ANDROID_HOME` 或 `local.properties` 里的 `sdk.dir`。

### 关于体积

Release 包约 26 MB（含 arm64 + x86_64），其中约 84% 是 ML Kit 的离线 OCR native 库；只保留 arm64 时约 15 MB。

### 关于签名

Release 目前用 **debug keystore** 签名（自用，不可上架）。正式发布前需要换自己的 keystore：

```kotlin
// app/build.gradle.kts
buildTypes.release {
    signingConfig = signingConfigs.getByName("release")  // 自己配
}
```

## 隐私

- 不联网也能用全部核心功能
- 没有账号、没有服务器、不上传任何数据
- AI 识别是唯一会外发数据的操作，且只在用户主动点击时发生；Key 只存在本机
- 完整备份文件在用户主动导出前不会离开手机

## 目录结构

```
EZstudy/
├─ app/src/main/java/com/tcnzhou/ezstudy/
│  ├─ MainActivity.kt
│  ├─ data/                      prefs / local(Room) / importer / remote / backup
│  ├─ ui/                        nav / practice / bank / quiz / homework / history /
│  │                             stats / wrongbook / importer / draftbox / backup /
│  │                             settings / profile / gallery / theme
│  └─ util/                      Grader / TimeText / ImageBase64
├─ app/src/main/res/             图标（自适应 + 单色层）、主题、字符串
├─ app/schemas/                  Room schema 导出
├─ docs/                         项目文档 + 截图
├─ tools/                        图标生成脚本（Python + Pillow）
└─ gradle/libs.versions.toml     依赖版本
```

## 已知限制

- 应用自己的定时通知已按需求移除，提醒依赖「写日历」交给系统日历
- 图片不打包进备份；导出的是纯 JSON
- 深色模式只做了主题层，没有逐页校色
- 主题图标（单色层）未在真机验证
- OCR 对手写体、复杂公式基本无效；这类题走 AI 识别通道
