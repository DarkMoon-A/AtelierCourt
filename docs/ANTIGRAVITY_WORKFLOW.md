# ATELIER COURT — Antigravity × Codex 自动化开发工作流

本文档沉淀本项目在 Windows 本地无 Android Studio 环境下的架构指挥、Codex CLI 实战调用规范、美学审核红线与 GitHub Actions 闭环流程，作为未来新开会话快速恢复上下文的参考。

## 1. 真相源与角色分工
- **唯一真相源**：根目录 `AGENTS.md`、`docs/PROJECT_SPEC.md` 与本文档共同约束项目范围与视觉规范。
- **Antigravity（总架构师 / 美学把关官 / CI 总指挥）**：
  - 负责通读需求与代码基线、拆解阶段任务与清晰验收标准；
  - 调度本地 Codex CLI 编写业务/UI 代码与单元测试；
  - 逐条核查美学铁律与编译风险；
  - 维护 `main` 分支提交与推送（禁止擅自创建多余分支），并通过 `gh` 监控云端构建与触发定点修复。
- **Codex CLI（主力实现执行器）**：
  - 负责按架构师任务书在工作区落地 Kotlin / Jetpack Compose 代码与 JUnit 单元测试。

## 2. Windows + `codex-cli 0.174.0` 避坑调用规范
1. **UTF-8 临时文件 + 管道喂入标准输入**（避免 PowerShell 中文参数转义问题与非交互 stdin 卡死）：
   - 先在项目根目录写入 UTF-8 无 BOM 的临时任务书 `.codex_task.txt`；
   - 再用 PowerShell 管道喂给 `codex exec` 的标准输入 `-`（注意 Windows PowerShell 5.1 传原生命令行需对内部双引号转义 `\"`）：
     ```powershell
     Get-Content -Raw -Encoding UTF8 .codex_task.txt | codex exec --sandbox workspace-write --config 'approval_policy=\"never\"' -
     ```
   - **启动自检**：检查启动头部日志，确认显示 `approval: never` 与 `sandbox: workspace-write`（若 PowerShell 引号导致 TOML 参数解析异常，立即改用兼容转义或等效参数，确保不会因 `on-request` 拒盘）。
2. **输出完成后进程挂起处理**：
   - `codex-cli 0.174.0` 在 Windows 管道调用模式下，打印完 `tokens used` 与最终结果后可能超过 30 秒仍不自动退出。
   - 观察到 `tokens used` 与最终结果输出完毕，且等待约 15 秒确认工作区文件写入已停止后，可安全终止后台进程，不可误判为失败。
3. **提交前清理**：
   - 执行 `git add` 前务必删除 `.codex_task.txt` 等所有临时文件，严禁提交入库。

## 3. 视觉美学红线（审查必检）
- **色彩体系（画廊极简白 × 竞技朱橙）**：
  - `CanvasGallery` `#F7F6F2`（宣纸白画布，配可选 ≤ 2.5% 极微宣纸肌理）
  - `SurfacePaper` `#FFFFFF`（纯白纸感主卡片）
  - `SurfaceStone` `#EFECE6`（暖石浅灰次级底色、肌群基础剪影、未解锁印章底）
  - `BorderHairline` `#E4E1DA`（`0.8dp` 极细描边，层级分界唯一手段）
  - `InkPrimary` `#141518` / `InkSecondary` `#6D7078` / `InkTertiary` `#A1A4AC`
  - `AccentCourtOrange` `#E84E1B`（唯一高饱和主色，单屏占比 ≤ 10%，每屏最多 1 个实心橙色主按钮）
  - `AccentOrangeTint` `#FCECE6`（极浅暖橙雾底、次级协同肌群）
  - `SemanticSage` `#2E7D6B`（松青绿：蛋白达标、RIR 2–3、向心阶段）
  - `SemanticOchre` `#B4691E`（赭金：温和提示、S+ 鎏金细框、高阶勋章）
  - `PhaseSlateBlue` `#3B6B8C`（普鲁士灰蓝：离心慢放阶段）
- **版式与去噪**：
  - 常驻卡片强制 `shadowElevation = 0.dp`（仅底部浮动计时胶囊与弹窗允许 `4.dp` 柔阴影）；
  - 页面左右边距 `20dp`、主区块间距 `24dp`、卡片内边距 `18dp–20dp`、主卡片圆角 `20dp`、按钮与输入格 `12dp`、胶囊 `999dp`；
  - 健身房核心实操热区 ≥ `48dp × 48dp`；
  - 所有重量、次数、倒计时、蛋白克数、刻点、藏品编号强制 `fontFeatureSettings = "tnum"`；
  - 严禁退回 Material 默认紫/蓝配色或重阴影。

## 4. 云端构建与阶段刹车纪律
- **构建流水线**：推送 `main` 自动触发 `.github/workflows/build-apk.yml`（JDK 17 + Gradle 8.9，`gradle testDebugUnitTest assembleDebug --stacktrace`，产物 `AtelierCourt-debug-apk`）。
- **CI 自愈闭环**：推送后用 `gh run watch` 实时盯完构建；若失败则通过 `gh run view --log-failed` 抓取末尾报错日志，调度 `codex exec` 定点修复并重推（单阶段最多自动重试 2 次）。
- **严格分阶段交付**：每次任务严格只执行一个 Phase；CI 变绿后立即停止并汇报改动文件清单、测试结果与 CI 运行号，未经用户真机验收与指令，严禁自动开启下一阶段。
