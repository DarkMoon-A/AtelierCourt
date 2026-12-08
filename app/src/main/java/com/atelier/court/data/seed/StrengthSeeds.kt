package com.atelier.court.data.seed

import com.atelier.court.data.local.DemoPhase
import com.atelier.court.data.local.DemoPhaseSegment
import com.atelier.court.data.local.Equipment
import com.atelier.court.data.local.Equipment.BARBELL
import com.atelier.court.data.local.Equipment.BODYWEIGHT
import com.atelier.court.data.local.Equipment.CABLE
import com.atelier.court.data.local.Equipment.DUMBBELL
import com.atelier.court.data.local.Equipment.EZ_BAR
import com.atelier.court.data.local.Equipment.HACK_SQUAT
import com.atelier.court.data.local.Equipment.LEG_PRESS
import com.atelier.court.data.local.Equipment.MACHINE
import com.atelier.court.data.local.Equipment.PENDULUM_SQUAT
import com.atelier.court.data.local.Equipment.PULL_UP_BAR
import com.atelier.court.data.local.Equipment.SMITH_MACHINE
import com.atelier.court.data.local.Equipment.STEP
import com.atelier.court.data.local.ExerciseEntity
import com.atelier.court.data.local.ScientificTier
import com.atelier.court.data.local.ScientificTier.A
import com.atelier.court.data.local.ScientificTier.A_PLUS
import com.atelier.court.data.local.ScientificTier.B
import com.atelier.court.data.local.ScientificTier.S
import com.atelier.court.data.local.ScientificTier.S_PLUS

internal object StrengthSeeds {
    val exercises = listOf(
        strength("leg_press", "腿举", LEG_PRESS, "股四头肌、臀大肌", "下放至骨盆仍贴垫、膝盖舒服的深度。"),
        strength("seated_leg_curl", "坐姿腿弯举", MACHINE, "腘绳肌", "固定大腿，屈膝发力，回程保持控制。"),
        strength("low_step_up", "低台阶登阶", STEP, "股四头肌、臀大肌", "从轻重量开始，前脚踩实，由台阶上的腿发力。"),
        strength("standing_calf_raise", "站姿提踵", MACHINE, "腓肠肌、比目鱼肌", "平稳升降，脚跟下放时保持前脚掌压力。"),
        strength("pallof_press", "绳索抗旋转推", CABLE, "腹斜肌、核心", "绳索与胸等高，推远双手时保持躯干正对前方。"),
        strength("chest_supported_row", "胸托划船", MACHINE, "上背、背阔肌", "胸部贴垫，肘略外展，拉向下胸。", S_PLUS),
        strength("neutral_lat_pulldown", "对握高位下拉", CABLE, "背阔肌、肱二头肌", "肘沿身体两侧向下，保持躯干角度稳定。", S),
        strength("narrow_seated_row", "窄距对握坐姿划船", CABLE, "背阔肌、上背", "肘贴近身体拉向腰侧，躯干稳定。", S),
        strength("reverse_fly", "反向飞鸟", DUMBBELL, "肩后束、上背", "轻重量外展上臂，肩膀保持放松。"),
        strength("barbell_bench_press", "杠铃平板卧推", BARBELL, "胸大肌、肱三头肌、肩前束", "肩背与脚掌稳定，受控下放至胸部再推起。"),
        strength("machine_shoulder_press", "器械肩推", MACHINE, "肩前束、肩中束、肱三头肌", "调节座椅使握把在肩附近，肩背贴垫，保持肋骨稳定。", A_PLUS),
        strength("lateral_raise", "侧平举", DUMBBELL, "肩中束", "微屈肘，在肩胛平面抬起，平稳回落。"),
        strength("triceps_pushdown", "绳索下压（直杆）", CABLE, "肱三头肌", "上臂靠近身体，平稳伸直肘部。", A),
        strength("overhead_cable_extension", "绳索过头臂屈伸（直杆／曲杆）", CABLE, "肱三头肌长头", "上臂保持上举，屈肘至舒适拉伸位后伸肘。", S_PLUS),

        strength("barbell_deadlift", "杠铃硬拉", BARBELL, "臀大肌、腘绳肌、竖脊肌", "杠靠近小腿，建立躯干张力后推地站起，保持杠贴近身体。"),
        strength("barbell_squat", "杠铃深蹲", BARBELL, "股四头肌、臀大肌", "调好安全杠，躯干撑稳，保持全脚掌着地。"),
        strength("goblet_squat", "哑铃杯式深蹲", DUMBBELL, "股四头肌、臀大肌", "哑铃抱在胸前，脚掌压实，膝盖沿脚尖方向屈伸。", B),
        strength("incline_db_chest_supported_row", "上斜凳胸托哑铃划船", DUMBBELL, "上背、背阔肌", "胸贴上斜凳，肘向后划，保持颈部自然。"),
        strength("machine_chest_press", "器械胸推", MACHINE, "胸大肌、肱三头肌、肩前束", "调座使握把约在胸部高度，先用较轻配重试推。"),
        strength("side_plank", "侧桥", BODYWEIGHT, "腹斜肌、核心", "肘在肩正下方，抬髋使头、躯干和腿接成直线。", timedHold = true),
        strength("db_overhead_extension", "哑铃过头臂屈伸", DUMBBELL, "肱三头肌长头", "双手托住哑铃，上臂保持上举，在舒适范围屈伸肘部。"),

        strength("wide_lat_pulldown", "宽距高位下拉", CABLE, "背阔肌、大圆肌", "用舒适的宽握，肘向下拉，回程允许肩胛上旋。", S),
        strength("half_kneeling_single_lat_pulldown", "半跪姿单臂高位下拉", CABLE, "背阔肌、大圆肌", "半跪固定骨盆，单臂肘部向同侧髋移动。", S),
        strength("meadows_row", "梅多斯划船（Meadows Row）", BARBELL, "上背、背阔肌", "地雷管固定杠铃一端，髋部支撑，单臂沿自然路径拉动。", S),
        strength("wide_seated_cable_row", "宽距绳索坐姿划船", CABLE, "上背、肩后束", "宽握让肘适度打开，握把拉向下胸。", S),
        strength("wide_pull_up", "宽距引体向上", PULL_UP_BAR, "背阔肌、大圆肌", "从稳定悬垂开始，肘向下拉，控制下降。", A),
        strength("neutral_pull_up", "对握引体向上", PULL_UP_BAR, "背阔肌、肱二头肌", "对握起拉，保持躯干稳定和完整回程。", A),
        strength("cross_body_lat_pulldown", "跨体绳索下拉", CABLE, "背阔肌", "从身体对侧上方开始，肘向同侧髋下拉。", A),
        strength("deficit_pendlay_row", "赤字潘德雷划船", BARBELL, "上背、背阔肌", "站在稳固的低垫上，髋铰链保持背部稳定，每次从静止起拉。", A),
        strength("one_arm_db_row", "单臂哑铃划船", DUMBBELL, "背阔肌、上背", "借凳支撑，肘朝髋部拉，回程让肩胛自然前伸。", A),
        strength("kroc_row", "Kroc 划船", DUMBBELL, "上背、背阔肌、前臂", "单手支撑，负重沿可控轨迹拉向身侧，回程保留活动幅度。", A),
        strength("seated_cable_face_pull", "坐姿绳索面拉", CABLE, "肩后束、上背", "坐稳后将绳拉向眼前，两手向两侧分开。", A),
        strength("supine_cable_face_pull", "仰卧绳索面拉", CABLE, "肩后束、上背", "仰卧稳定躯干，将绳拉向脸部两侧。", A),
        strength("straight_arm_pulldown", "绳索直臂下压", CABLE, "背阔肌、大圆肌", "肘保持微屈，从肩关节带动双手下压至大腿前。", A),
        strength("db_pullover", "哑铃仰卧拉举", DUMBBELL, "背阔肌、胸大肌", "肘微屈，上臂向头后移动至肩部舒适范围，再拉回。", A),

        strength("hack_squat", "哈克深蹲", HACK_SQUAT, "股四头肌、臀大肌", "肩背贴垫，屈髋屈膝下放，保持全脚掌接触踏板。", S_PLUS),
        strength("high_bar_squat", "高杠杠铃背蹲", BARBELL, "股四头肌、臀大肌", "杠放在斜方肌上部，躯干撑稳，脚掌保持贴地。", S),
        strength("pendulum_squat", "钟摆深蹲", PENDULUM_SQUAT, "股四头肌、臀大肌", "背贴垫，沿器械弧线下蹲至可控深度。", S),
        strength("smith_squat", "史密斯深蹲", SMITH_MACHINE, "股四头肌、臀大肌", "先设安全限位，按导轨角度选择能稳定屈伸的站位。", S),
        strength("bulgarian_split_squat", "保加利亚分腿蹲", DUMBBELL, "股四头肌、臀大肌", "后脚搁在低凳，前脚踩实，沿前腿可控范围下蹲。", S, recommendedSets = 2),
        strength("front_squat", "杠铃前蹲", BARBELL, "股四头肌、核心", "杠放在肩前，保持肘抬高，脚掌稳定。", A),
        strength("low_bar_squat", "低杠深蹲", BARBELL, "股四头肌、臀大肌", "杠放肩胛棘下方，髋和膝协调屈伸。", A),
        strength("inclined_leg_press", "45° 腿举", LEG_PRESS, "股四头肌、臀大肌", "背臀贴垫，沿斜轨受控下放，用全脚掌推起。", A),
        strength("reclined_leg_extension", "靠背后倾坐姿腿屈伸", MACHINE, "股四头肌、股直肌", "在器械允许范围内后倾靠背，膝对转轴，平稳屈伸。", A),
        strength("reverse_nordic", "反向北欧腿屈伸", BODYWEIGHT, "股四头肌、股直肌", "跪垫上夹紧臀部，从膝处控制整体后倾并返回。", A),
        strength("lunge", "弓步蹲", BODYWEIGHT, "股四头肌、臀大肌", "迈步后用前脚全掌承重，膝盖随脚尖方向弯曲。", B),
        strength("sissy_squat", "西斯深蹲", BODYWEIGHT, "股四头肌", "握支撑物保持平衡，在膝部舒适范围内屈伸。", B),

        strength("ez_skull_crusher", "EZ 杆仰卧臂屈伸", EZ_BAR, "肱三头肌长头", "让杆沿弧线移向头后，伸肘回到上方。", S),
        strength("rope_overhead_extension", "绳索过头臂屈伸（绳柄）", CABLE, "肱三头肌长头", "握住绳柄两端，在上臂上举时完成平稳屈伸。", A),
        strength("katana_extension", "武士刀绳索臂屈伸", CABLE, "肱三头肌长头", "背向滑轮，将绳索从肩后斜向上前方伸出。", A),
        strength("one_arm_db_overhead_extension", "单臂哑铃过头臂屈伸", DUMBBELL, "肱三头肌长头", "单手上举哑铃，稳住上臂后屈伸肘部。", A),
        strength("db_skull_crusher", "哑铃仰卧臂屈伸", DUMBBELL, "肱三头肌", "两侧独立屈肘，哑铃沿头侧下放再伸肘。", A),
        strength("smith_jm_press", "史密斯 JM 推", SMITH_MACHINE, "肱三头肌", "设好限位，肘在舒适范围前移，压下再伸肘。", A),
        strength("cable_kickback", "绳索后踢", CABLE, "肱三头肌", "上臂保持在躯干后侧，沿绳索阻力方向伸肘。", A),
        strength("close_grip_bench_press", "窄距卧推", BARBELL, "肱三头肌、胸大肌", "握距约肩宽，稳定手腕，肘部随下放自然靠近躯干。", A),

        strength("cable_lateral_raise", "绳索侧平举（滑轮手部高度）", CABLE, "肩中束", "滑轮调至手自然下垂的高度，受控侧举。", S_PLUS),
        strength("cable_y_raise", "绳索 Y 字平举", CABLE, "肩中束、肩前束", "双臂沿斜上方抬成 Y 形，允许肩胛自然转动。", S),
        strength("dual_behind_back_cuffed_raise", "背后扣腕双侧绳索侧平举", CABLE, "肩中束", "腕带从背后连接交叉绳索，两侧同步抬起。", S),
        strength("side_seated_reverse_pec_deck", "侧坐单臂反向蝴蝶机", MACHINE, "肩后束", "侧坐贴稳靠垫，单臂沿肩水平外展。", S),
        strength("reverse_cable_crossover", "反向绳索交叉飞鸟", CABLE, "肩后束、上背", "交叉握持绳索，肘微屈，将双手向两侧打开。", S),
        strength("standing_machine_lateral_raise", "站姿器械侧平举", MACHINE, "肩中束", "调整支点高度，以肘带动扶垫抬起。", A_PLUS),
        strength("seated_db_shoulder_press", "坐姿哑铃肩推", DUMBBELL, "肩前束、肩中束、肱三头肌", "靠背支撑躯干，哑铃从肩侧向上推。", A),
        strength("lean_in_db_lateral_raise", "向内倾斜哑铃侧平举", DUMBBELL, "肩中束", "扶稳支架并向内侧倾斜，在受控范围抬起外侧手臂。", A),
        strength("arnold_side_lying_raise", "阿诺德侧卧哑铃侧平举", DUMBBELL, "肩中束", "侧卧固定躯干，哑铃从身前沿侧举路径抬起。", A),
        strength("cable_face_pull", "绳索面拉", CABLE, "肩后束、上背", "绳索调至面部附近，拉向两颊时保持颈部自然。", A),
    )

    private fun strength(
        id: String,
        name: String,
        equipment: Equipment,
        muscles: String,
        cue: String,
        tier: ScientificTier? = null,
        recommendedSets: Int? = null,
        timedHold: Boolean = false,
    ) = ExerciseEntity(
        id = id,
        name = name,
        muscles = muscles.split('、'),
        equipment = equipment,
        tier = tier,
        cue = cue,
        recommendedSets = recommendedSets,
        demoPhases = if (timedHold) emptyList() else listOf(
            DemoPhaseSegment(DemoPhase.SETUP, cue),
            DemoPhaseSegment(DemoPhase.ECCENTRIC, "沿动作轨迹控制负荷回到拉长的位置。", tempoMinSeconds = 2, tempoMaxSeconds = 4),
            DemoPhaseSegment(DemoPhase.STRETCH, "到达目标肌肉有张力且关节舒适的位置。"),
            DemoPhaseSegment(DemoPhase.CONCENTRIC, "稳定发力，沿原轨迹完成动作。"),
        ),
    )
}
