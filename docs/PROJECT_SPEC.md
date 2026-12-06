# ATELIER COURT — Android App Technical & Aesthetic Specification (v0.5)

## 1. 角色、架构与云端构建基线
你是一名兼具工业级工程素养与极简视觉审美的资深 Android 架构师（Kotlin / Jetpack Compose）。请从零构建一款名为 **ATELIER COURT**（包名 `com.atelier.court`）的离线优先个人力量与体能训练 Android 应用。

核心五大支柱：
1. **自由编排的多计划训练引擎**（内置完整三分化计划作为可随时编辑、克隆或重置的模板）。
2. **科学分级动作库与 3D/视频分段学习器**（支持本地视频 A–B 循环、YouTube 教学分段跳转与 3D 模型接口）。
3. **无焦虑蛋白追踪与周/月复盘防过度训练护栏**。
4. **画廊极简白 × 竞技朱橙的艺术级极简 UI**。
5. **雕塑感几何印章勋章馆与自律刻点犒赏库**。

### 强制技术栈与云端可编译规范
- **构建基线**：Kotlin `2.0.21` + AGP `8.7.2` + Gradle `8.9` + JDK `17`，`compileSdk = 35`，`minSdk = 26`，`targetSdk = 35`；`gradle.properties` 开启 `android.useAndroidX=true` 和 `android.nonTransitiveRClass=true`。
- **云端 CI 适配**：仓库已预置 `.github/workflows/build-apk.yml`（JDK 17 + Gradle 8.9 执行 `gradle testDebugUnitTest assembleDebug`）。严禁引入无法从 Google Maven / Maven Central 解析的不稳定快照库，确保每个 Phase 合并后均能一次性编出可安装 APK。
- **架构与持久化**：Clean Architecture + MVVM（`data` / `domain` / `ui` 三层解耦），UDF 单向数据流，Room Database（离线优先、软删除、自动预置全量种子数据）+ DataStore Preferences + Hilt + WorkManager + Kotlinx Serialization（JSON/CSV 完整备份导出与导入）。
- **多媒体与 3D 渲染**：
  - 本地/直链视频分段：`androidx.media3:media3-exoplayer` + `media3-ui`（毫秒级 A–B 阶段循环、`0.5x / 0.75x / 1.0x` 变速）。
  - YouTube 教学分段：`com.pierfrancescosoffritti.androidyoutubeplayer:core`（通过 `AndroidView` 嵌入播放下述 8 条视频并按秒数跳转）。
  - 3D 与艺术降级画布：抽象 `Model3DViewer` 接口（支持用户导入本地 `.glb` 路径与视角配置），当无 `.glb` 或视频文件时默认渲染**极简线性节奏节拍画布（Compose Canvas）**，以精致的几何呼吸轨迹实时演示离心/拉伸/向心节奏。
- **矢量勋章与图表**：纯 Compose `Canvas` 构建参数化几何印章（`ArtisticMedalEmblem`）与极简单细线折线图，零冗余三方依赖冲突。

---

## 2. 画廊极简白 × 竞技朱橙设计系统（Design System — 严格执行）

### 2.1 色彩规范（Gallery Minimalist White × Court Orange）
| Token 名称 | Hex 值 | 使用场景与艺术语义 |
| :--- | :--- | :--- |
| `CanvasGallery` | `#F7F6F2` | 全局温润宣纸白画布，柔和不刺眼，营造画廊呼吸感 |
| `SurfacePaper` | `#FFFFFF` | 纯白纸感主卡片（训练卡、计划卡、勋章展签、犒赏票根） |
| `SurfaceStone` | `#EFECE6` | 暖石浅灰次级底色（输入框、超出组数的留空置灰格、未解锁印章底） |
| `BorderHairline` | `#E4E1DA` | `0.8dp` 建筑极细描边，作为层级分界线的唯一手段 |
| `InkPrimary` | `#141518` | 曜石碳黑（主标题、超大号等宽数字、主细线图标） |
| `InkSecondary` | `#6D7078` | 冷静岩灰（动作要点、上次记录 Ghost Text、次级说明） |
| `InkTertiary` | `#A1A4AC` | 浅铅灰（日期编号、英文细字眉标、禁用态文案） |
| `AccentCourtOrange` | `#E84E1B` | **竞技朱橙（唯一高饱和主色）**：主 CTA、完成组勾选、计时弧、拉伸位高亮、勋章点亮 |
| `AccentOrangeTint` | `#FCECE6` | 极浅暖橙雾底（当前日期高亮、选中态微底色、温和提示条） |
| `SemanticSage` | `#2E7D6B` | 低饱和松青绿（蛋白达标、渐进超负荷突破、向心发力阶段） |
| `SemanticOchre` | `#B4691E` | 沉稳赭金（安全警示、同日打球错开提醒、`S+` 鎏金细边、高阶勋章） |
| `PhaseSlateBlue` | `#3B6B8C` | 普鲁士灰蓝（3D/视频拆解时间轴——离心控制 2–4 秒阶段） |

### 2.2 极简防嘈杂铁律（Anti-Clutter Rules）
1. **建筑级留白**：页面左右外边距 `20dp`，主区块垂直间距 `24dp`，卡片内边距 `18dp–20dp`；禁止堆砌装饰插画、复杂渐变或花哨角标。
2. **零阴影扁平纸感**：常驻卡片强制 `shadowElevation = 0.dp`，严格依靠 `CanvasGallery` 与 `SurfacePaper` + `0.8dp BorderHairline` 形成层次；仅底部浮动计时胶囊和弹窗允许 `4.dp` 柔阴影。
3. **10% 色彩克制**：单屏内 `AccentCourtOrange` 视觉占比不超过 10%，**每屏最多 1 个实心橙色主按钮**，其余次级操作退让为 `1dp` 细线描边或纯文字按钮。
4. **瑞士杂志排版与等宽数字**：区块上方配极简英文细字眉标（`10sp`, `LetterSpacing = 1.4sp`, `InkTertiary`, 全大写，如 `SESSION 01 · TODAY`、`TROPHY ARCHIVE`）；重量、次数、倒计时、蛋白克数、刻点与藏品编号全部强制 `fontFeatureSettings = "tnum"`。
5. **单手防误触**：健身房核心实操按钮最小热区 `48dp × 48dp`；圆角规范：主卡片 `20dp`、按钮与输入格 `12dp`、胶囊 `999dp`。

---

## 3. 核心业务逻辑与预置种子数据

### 3.1 动态多计划引擎（用户完全可增删改）
- 支持创建任意数量的训练计划（不限于 3 天，可按星期绑定或按 `Day 1..N` 循环推进），支持切换启用、克隆计划与一键恢复内置默认模板。
- 训练日内支持从动作库多选添加动作、拖拽调整顺序，并独立定制目标组数（`1..8`）、目标次数区间或时长（秒）、组间休息、目标余力（RIR）、单侧开关、月度基准追踪标记与肩肘不适跳过开关。
- 所有编辑与删除采用软删除（`isArchived = true`）与训练日志快照，绝不破坏历史记录。

### 3.2 内置默认模板：体能与综合素质三分化（可自由编辑或重置）
- **周排程与篮球协调**：周二上午「A 腿和核心（5 动作·12 工作组）」、周四上午「B 拉（4 动作·11 工作组，晚可打球）」、周六「C 推（5 动作·13 工作组，同日打球弹窗提示尽量与力量训练错开几小时）」；周一/三/五标为主动恢复（散步、轻松投篮或轻松游泳），周末其余时间灵活排球局。
- **工作组明细（统一留约 2–3 次余力 / RIR 2–3）**：
  - **A 腿和核心**：腿举 `3×8–12`（休 120–180s，下放到骨盆仍贴垫、膝盖舒服的位置；可与 50kg `3×6–8` 杠铃深蹲互斥替换、不叠加）、坐姿腿弯举 `3×10–15`（休 90–120s，回程有控制）、低台阶登阶 `2×8–10/侧`（单侧，左右做完再休 90–120s，轻重量前脚踩实）、站姿提踵 `2×12–15`（休 60–90s）、绳索抗旋转推 `2×8–12/侧`（单侧，休 60–90s，前推躯干不旋转）。
  - **B 拉**：胸托划船 `3×8–12`（休 120–180s，胸贴垫、肘略向外拉向下胸，默认月度基准追踪）、对握高位下拉 `3×8–12`（休 120s，肘朝身侧下拉不连续后仰借力）、窄距对握坐姿划船 `2×10–15`（休 90–120s，肘贴身拉向腰侧不甩躯干）、反向飞鸟 `3×12–20`（休 60–90s，小重量别猛耸肩）。
  - **C 推**：杠铃平板卧推 `3×8–12`（休 120–180s，先试 30kg×8，无保护架且无人保护弹窗提示换器械胸推）、器械肩推 `2×8–12`（休 120s，配重单独试，不用 20kg 杆换算）、侧平举 `3×12–20`（休 60–90s，5kg/手若不借力且留 2–3 次就保留）、绳索下压 `3×10–15`（休 60–90s，上臂固定平稳伸肘）、绳索过头臂屈伸 `2×10–15`（休 60–90s，提供“肩肘不适跳过”快捷开关）。
- **热身与可选拉伸**：前置 5 分钟快走/轻踩车 + 当日轻量热身组（不计入工作组）；练后提供可一键跳过的 20–30 秒/侧单轮温和拉伸（注明时间紧可跳，无可靠证据证明能明显减少练后酸痛）。

### 3.3 全量可扩展科学动作库与双模学习器
支持搜索、多维筛选（肌群/细分肌头、器械、科学梯队 `S+/S/A/B`、`SHRed 防伤`、`投篮基本功`、收藏/自定义）及用户自建动作，首次启动预置全量动作：
- **核心三分化与 5 组器械替换动作**：上述 14 个核心动作 + 杠铃深蹲、哑铃杯式深蹲、上斜凳胸托哑铃划船、器械胸推、侧桥、哑铃过头臂屈伸。
- **背部科学增肌梯队**：`S+` 胸托划船；`S` 宽距高位下拉、对握高位下拉、半跪姿单臂高位下拉、梅多斯划船（Meadows Row）、窄距/宽距绳索坐姿划船；`A` 宽距/对握引体向上、跨体绳索下拉、赤字潘德雷划船、单臂哑铃划船、Kroc 划船、坐姿/仰卧绳索面拉、绳索直臂下压、哑铃仰卧拉举。
- **腿部/股四头肌科学增肌梯队**：`S+` 哈克深蹲；`S` 高杠杠铃背蹲、钟摆深蹲、史密斯深蹲、保加利亚分腿蹲（推荐 2 组）；`A` 杠铃前蹲、低杠深蹲、45° 腿举、靠背后倾坐姿腿屈伸（拉伸股直肌）、反向北欧腿屈伸；`B` 哑铃杯式深蹲、弓步蹲、西斯深蹲。
- **三头肌科学增肌梯队**：`S+` 绳索过头臂屈伸（直杆/曲杆，拉伸长头）；`S` EZ 杆仰卧臂屈伸（向头后弧线拉伸）；`A` 直杆绳索下压、绳索过头臂屈伸（绳柄）、武士刀绳索臂屈伸、单臂哑铃过头臂屈伸、哑铃仰卧臂屈伸、史密斯 JM 推、绳索后踢、窄距卧推。
- **肩部科学增肌梯队**：`S+` 绳索侧平举（滑轮手部高度）；`S` 绳索 Y 字平举、背后扣腕双侧绳索侧平举、侧坐单臂反向蝴蝶机、反向绳索交叉飞鸟；`A+` 器械肩推、站姿器械侧平举；`A` 坐姿哑铃肩推、向内倾斜哑铃侧平举、阿诺德侧卧哑铃侧平举、绳索面拉。
- **SHRed 篮球防伤神经肌肉热身库**：支持 `Level 1 / Level 2` 切换，包含慢跑、斜向滑步/交叉步（Carioca）、前跳/侧跳落地缓冲（膝盖对准脚尖不内扣）、单脚越线跳、平板/单脚平板、侧桥/穿针侧桥、北欧腿弯举、多方向弓步与单腿接抛球平衡。
- **篮球技术 · 轻松投篮基本功卡片**：内置 Jr. NBA 四步跳投拆解（下盘平衡、手肘内收“U”型起手、高位柔和出手、由下至上一体发力与肘外翻错姿纠偏）。
- **双模阶段学习模型（`DemoPhaseSegment`）**：按 `SETUP`（起始定位）→ `ECCENTRIC`（2–4 秒离心慢放，`PhaseSlateBlue`）→ `STRETCH`（底部充分拉伸位，`AccentCourtOrange`）→ `CONCENTRIC`（受控发力向心，`SemanticSage`）拆解；点击时间轴任意阶段锁定 A–B 循环慢放，支持用户导入本地 `.mp4/.glb` 或绑定链接打点。

### 3.4 器械替换引擎、蛋白追踪与周期复盘护栏
- **器械被占一键替换**：内置 5 组预置规则（腿举机→哑铃杯式深蹲 `3×8–12` 休 120s；胸托划船器→上斜凳胸托哑铃划船；卧推台→器械胸推并提醒配重重选；龙门架核心→侧桥 `2×20–30s/侧` 自动切动作计时器；龙门架三头→合并下压与过头为单动作哑铃过头 `3×10–15` 休 60–90s），同时支持按同肌群 `S+/S/A` 级动作动态替换并保存自定义规则。
- **无焦虑蛋白追踪**：默认 `110–125g / 天`（常用基准 110g，不鼓励硬凑 140g，支持自定义），默认四段（早 20g / 午 35g / 15:30–17:00 加餐 20g：半份粉 12g + 约 8g 奶或豆浆 / 晚 35g），支持“高蛋白酸奶 / 茶叶蛋+豆浆”一键替换与球前补易消化主食/水果提示；WorkManager 仅用于加餐防忘，**绝不设练后 30 分钟焦虑倒计时**。
- **周/月复盘与加量护栏**：动态渲染当周组次矩阵（多余组列置灰标 `— 留空`），记录周平均晨重、腰围、高强度球局次数与 3 项复盘；月度趋势追踪晨重、腰围与基准动作（默认胸托划船），附减脂保肌弹跳收益参考（每减约 5 磅纯脂肪通常可对应 1.5–2 英寸弹跳增益）；内置加量护栏——仅连续 2 周恢复顺利、打球不受拖累且重点动作停滞时才建议单项 +1 组，并提供一键撤回。

### 3.5 雕塑感几何勋章馆与自我犒赏库
- **12 枚预置几何印章勋章（自动规则引擎判定 + 支持用户自铸专属勋章）**：
  1. 初印（首次完整力量训练）
  2. 破壁（首次达成渐进超负荷破纪录）
  3. 周律（单周完成启用计划的全部预定力量日）
  4. 蛋白守恒（连续 5 天蛋白落入目标区间）
  5. 球场先觉（累计完成 5 次 SHRed 篮球防伤热身）
  6. 应变自如（使用器械替换顺利完成训练）
  7. 基石刻痕（基准动作连续 2 个月稳步提升）
  8. 球场双栖（同周完成力量与球局且复盘恢复顺畅）
  9. 静思录（连续 4 周完成周记录与复盘）
  10. 十炼（累计 10 次力量训练）
  11. 秩序建筑师（首次自主创建或深度定制计划/动作）
  12. 百炼之躯（累计 50 次力量训练）
  解锁时弹出美术馆展签式「授勋卡片」（带藏品编号如 `ARCHIVE NO. 001`、触觉轻震与暖石→朱橙微光动效）。
- **自律刻点（Sparks）与自我犒赏库（只增不减，绝不因休息扣分）**：完成力量训练 `+30`、蛋白达标 `+15`、SHRed 热身 `+15`、周复盘 `+25`、单次破纪录 `+10`（单次封顶 `+20`）、解锁新勋章 `+25`。预置 4 项可编辑犒赏（`60` 特调饮品 / `120` 电影与自由餐 / `240` 训练小物 / `500` 实战球鞋或短途出游），点数足够时通过极简橙色右滑条核销，生成带编号的票根质感「犒赏兑现券」归档留念。

---

## 4. 数据库架构（Room Schema v3）
实现规范化 Entities、DAOs 与 Repository：
1. **动作与媒体**：`ExerciseEntity`、`ExerciseMediaEntity`（支持 `MODEL_3D_GLB` / `LOCAL_VIDEO` / `YOUTUBE_SEGMENT` / `EXTERNAL_URL` 及 `phasesJson`）。
2. **动态计划**：`TrainingPlanEntity`、`PlanDayEntity`、`PlanDayExerciseEntity`、`EquipmentSwapRuleEntity`。
3. **训练与补给日志**：`WorkoutSessionEntity`、`SetLogEntity`、`ProteinConfigEntity`、`ProteinDailyLogEntity`、`BasketballWarmupLogEntity`。
4. **周期复盘**：`WeeklyReviewEntity`、`MonthlyReviewEntity`。
5. **荣誉与激励**：`MedalEntity`、`MedalUnlockEntity`、`SparkLedgerEntity`、`RewardItemEntity`、`RewardRedemptionEntity`。

---

## 5. 无噪信息架构与核心页面（5 Tab 极简底部导航）
底部 5 栏采用极细线图标 + 极细朱橙指示点：`今日` · `计划` · `动作` · `补给` · `复盘`。
1. **`TodayScreen`**：顶部杂志风日期与右上角极简「刻点 + 小印章」直达胶囊；中部高留白纯白 Hero Card + 全屏唯一实心朱橙主按钮；下方 4 段细线蛋白打卡条，以及并列的「SHRed 防伤热身」与「轻松投篮基本功」轻巧入口。
2. **`PlanListScreen` & `PlanEditorScreen`**：多计划管理、增删训练日、拖拽动作排序、内嵌步进器改组数/次数/休息与批量从动作库添加。
3. **`ExerciseLibraryScreen` & `ExerciseDetailScreen`**：细线搜索与多维筛选；详情页顶部 `16:10` 暖石视口支持 `3D/节奏画布 | 视频分段` 切换，下方三色阶段时间轴（离心蓝 / 拉伸橙 / 向心绿）循环慢放，支持用户自导本地视频/打点。
4. **`ActiveWorkoutScreen`**：顶部三段细进度线（热身→正式组→拉伸）；动态渲染 `1..N` 组大号等宽输入行；点击动作名滑出快捷学习抽屉不中断计时；完成组触发震动并浮现底部深墨黑/朱橙进度环倒计时胶囊；完赛触发进步或勋章时弹出「训练总结 + 刻点入账 + 授勋展签」。
5. **`NutritionScreen`**：大号等宽目标刻度 + 四张高留白时段卡 + 一键备选食物切换与加餐防忘开关。
6. **`ReviewAndHonorsScreen`**：顶部无底色细线三段 Tab——`周期复盘`、`勋章展馆`、`自我犒赏`。

---

## 6. 参考文档、8 条完整视频原链与素材指引

### 6.1 本地参考文档与内嵌超链接提取
- 文档位置：`docs/体能与综合素质训练计划.docx` 与 `docs/体能与综合素质训练计划.pdf`。
- Phase 1 编写纯 Python 标准库脚本 `scripts/extract_doc_links.py`（直接用标准库 `zipfile` + `xml.etree.ElementTree` 解析 `.docx` 的 `word/_rels/document.xml.rels`，无需第三方包），提取内嵌示范超链接并输出 `app/src/main/assets/seed_exercise_media.json`，代码内同时提供完整内置兜底数据。

### 6.2 全量 8 条已验证 YouTube 视频原链（预置进 `YOUTUBE_SEGMENT`）
| 视频标题 | 完整原始链接（YouTube） | Video ID | 接入模块与预设分段 |
| :--- | :--- | :--- | :--- |
| How To Train For Pure Muscle Growth | `https://www.youtube.com/watch?v=71op1DQ2gyo` | `71op1DQ2gyo` | 科学增肌 5 原则参考卡（离心 2–4s、充分拉伸、RIR、SFR、渐进超负荷） |
| The Best And Worst Back Exercises (Ranked By Science) | `https://www.youtube.com/watch?v=jLvqKgW-_G8` | `jLvqKgW-_G8` | 背部 S+/S/A 级动作库示范与拆解参考 |
| The Best And Worst Shoulder Exercises | `https://www.youtube.com/watch?v=SgyUoY0IZ7A` | `SgyUoY0IZ7A` | 肩部前/中/后束 S+/S/A 级动作库示范参考 |
| The Best & Worst TRICEPS Exercises (Ranked Using Science) | `https://www.youtube.com/watch?v=OpRMRhr0Ycc` | `OpRMRhr0Ycc` | 三头肌 S+/S/A 级动作库示范（直杆下压、过头拉伸长头等） |
| The Best & Worst QUAD Exercises (Ranked Using Science) | `https://www.youtube.com/watch?v=kIXcoivzGf8` | `kIXcoivzGf8` | 腿部/股四头肌 S+/S/A 级动作库示范参考 |
| SHRED Injuries: Basketball NMT Warmup 2017 | `https://www.youtube.com/watch?v=QLvB9eTC5J8` | `QLvB9eTC5J8` | 篮球防伤神经肌肉热身模块（Level 1 / Level 2） |
| Anyone Can Jump 40+ Inches (If You Do THESE 5 Things) | `https://www.youtube.com/watch?v=rp-fnzx5lr8` | `rp-fnzx5lr8` | 月度复盘页弹跳与减脂保肌收益参考（每减约 5 磅纯脂增益 1.5–2 英寸） |
| Fundamentals Of Shooting (Jr. NBA / Allan Houston) | `http://www.youtube.com/watch?v=t7ciq_x4138` | `t7ciq_x4138` | 轻松投篮/主动恢复日技术卡；预设 4 段循环：`12s` 下盘平衡、`41s` 肘部内收“U”型位、`69s` 高位出手、`127s` 肘外翻错姿纠偏 |

### 6.3 图标、字体与扩展兼容
- 图标采用统一 `1.5dp` 极细线风格（参考 Lucide / Phosphor Light），以纯 Compose `ImageVector` 或内置 Vector Drawable 实现，零外部拉取风险。
- 字体使用系统无衬线字体配合 `fontFeatureSettings = "tnum"` 与瑞士杂志字距规范，确保离线稳定构建。
- 动作库导入预留兼容 `yuhonas/free-exercise-db` JSON 结构，3D 视图预留本地 `.glb` 导入接口。

---

## 7. 分 5 阶段交付路线（每阶段均须可直接编出 APK）
- **Phase 1（工程骨架、脚本与全量数据库）**：从零创建完整 Android Gradle 工程、保留并验证 `.github/workflows/build-apk.yml`、创建画廊极简白风格占位 `MainActivity`、编写纯标准库 `scripts/extract_doc_links.py`，并完整实现 Room Schema v3 Entities / DAOs / TypeConverters 与全量种子数据。
- **Phase 2（核心领域引擎与单元测试）**：实现动态计划 CRUD 与排序、5 组器械替换与三头合并引擎、视频阶段切片解析、渐进超负荷与加量护栏、`MedalEvaluatorUseCase`、`SparkAndRewardUseCase`、JSON/CSV 备份恢复及核心 JUnit 单元测试。
- **Phase 3（画廊极简白设计系统与艺术组件）**：完整落地第 2 节 `Theme.kt`、零阴影细线卡片、浮动倒计时胶囊、4 段细线蛋白条、右滑核销条、`ArtisticMedalEmblem`（Canvas 参数化几何印章与微光动效）与 `ExerciseDemoViewer`（YouTube 分段跳转 + Media3 本地循环 + 极简线性节奏画布）。
- **Phase 4（计划编排、动作库与双模学习页）**：实现 `PlanListScreen`、`PlanEditorScreen`、`ExerciseLibraryScreen`、`ExerciseEditorSheet`（自定义动作与媒体打点）及 `ExerciseDetailScreen`。
- **Phase 5（今日画布、沉浸执行、补给、复盘与荣誉闭环）**：实现 `TodayScreen`、`ActiveWorkoutScreen`（含快捷动作演示抽屉与完赛授勋展签）、`NutritionScreen`、`ReviewAndHonorsScreen`（周期复盘/勋章展馆/自我犒赏）、极简 5 Tab 底部导航与 WorkManager 防忘提醒。
---

## 8. 开源标杆精华融合补丁（v0.6 增量规范 — 适用于 Phase 2–5）

在严格遵守第 2 节「画廊极简白 × 竞技朱橙」与零嘈杂铁律的前提下，融合 KUAN 館、LibreFit、openGym、Forge-Fitness 与 wger 的最佳实践：

### 8.1 后端与领域引擎增强（Phase 2 落地）
1. **实时自动存盘与断点续练（源自 Forge-Fitness）**：
   - 为 `WorkoutSessionEntity` 增量扩展状态字段（`status`: `IN_PROGRESS` / `COMPLETED`、`lastUpdatedAt`），或通过安全 Schema 升级（升级 Room version 并配置 `fallbackToDestructiveMigration()` 兼容开发阶段）实现每次勾选/输入组数据实时落库。
   - 新增 `ResumeActiveSessionUseCase`：启动应用时自动检测是否存在 `IN_PROGRESS` 会话，确保健身房切后台、接电话或进程被杀后零数据丢失。
   - 所有种子数据初始化与动作 JSON 解析严格在 `Dispatchers.IO` 后台执行，防止主线程卡顿。
2. **可解释的渐进超负荷与双渐进引擎（源自 KUAN 館）**：
   - 在渐进超负荷与加量护栏评估器中集成 **Epley 1RM 估算**（$1RM = w \times (1 + r / 30)$）与 **双渐进（Double Progression）规则**。
   - 输出结构化 `ProgressionAdvice(actionType, suggestedWeightKg, suggestedReps, reasonText)`：每条处方必须附带一句克制清晰的中文原因说明（如“最近 2 次均完成目标上限次数且 RIR ≥ 2，下次可尝试小幅加量”或“连续 2 周恢复良好但重量停滞，可考虑为胸托划船 +1 组”）。
3. **精细组记录属性（源自 openGym）**：
   - `SetLogEntity` 支持区分组类型（`WARMUP` / `WORKING`）与结构化 `rirValue: Int?`（用于 RIR 2–3 松青达标色标与过劳预警）。

### 8.2 画廊视觉与核心组件增强（Phase 3 落地）
1. **极微宣纸肌理（源自 KUAN 館）**：
   - 在 `CanvasGallery (#F7F6F2)` 上提供可选的超轻微纸纹叠加层（透明度 ≤ 2.5%，不降低文字对比度，不引入高耗电动画），强化艺术版画与画廊质感。
2. **正背面分层肌群矢量图 `AnatomicalMuscleMap`（源自 wger + openGym）**：
   - 使用 Compose `Canvas` / 分层 `ImageVector` 绘制极简建筑线条风格的人体正背面轮廓。
   - 配色严格锁定设计系统：基础剪影 `SurfaceStone (#EFECE6)` + 极细描边 `BorderHairline (#E4E1DA)`，主目标肌群高亮 `AccentCourtOrange (#E84E1B)`，次级协同肌群浅染 `AccentOrangeTint (#FCECE6)`。
   - 提供两种尺寸变体：`Compact`（用于今日 Hero Card 与计划日卡片预览）和 `Full`（用于动作详情页正背面双视图展示）。
3. **单侧换边计时与静音微闪提醒（源自 KUAN 館 + openGym）**：
   - 底部浮动计时胶囊新增「单侧模式（左 → 换边轻震 → 右 → 自动开启组间休息）」，精准服务于低台阶登阶、绳索抗旋转推与侧桥。
   - 倒计时归零时，除双段轻震动与可开关提示音外，增加持续 600ms 的**屏幕极细朱橙边缘微闪提示**，适应健身房戴耳机或嘈杂环境。

### 8.3 交互细节升级（Phase 4 & 5 落地）
1. **极速组合筛选与零弹窗记录（源自 LibreFit）**：动作库支持肌群 × 器械 × 科学梯队组合一键过滤并实时显示匹配计数；训练执行页保持全部行内直接输入。
2. **健身房单手防坑交互（源自 openGym + Forge-Fitness）**：
   - `ActiveWorkoutScreen` 进入训练后默认保持屏幕常亮（`KeepScreenOn`，顶部菜单可一键关闭）。
   - 组输入行支持**一键复制上一组数据**与左滑删除；RIR 标签按区间着色（RIR 2–3 呈现 `SemanticSage` 松青绿，RIR 0–1 呈现 `SemanticOchre` 赭金温和提示）。
   - `TodayScreen` 检测到未完成草稿会话时，在顶部浮现极简细线恢复条「继续上次未完成的训练」。
   - 周历与连胜节拍采用**宽容恢复日设计**（周一/三/五主动恢复日与篮球日不标红、不断签、不扣分）。