package com.atelier.court.data.seed

import com.atelier.court.data.local.Equipment
import com.atelier.court.data.local.ExerciseEntity
import com.atelier.court.data.local.ExerciseKind
import com.atelier.court.data.local.WarmupLevel
import com.atelier.court.data.local.WarmupLevel.LEVEL_1
import com.atelier.court.data.local.WarmupLevel.LEVEL_2
import com.atelier.court.data.local.WarmupPrescription

internal object CourtSeeds {
    // Progressions follow the University of Calgary SHRED basketball drill catalogue.
    val warmup = listOf(
        drill("shred_jog", "渐进慢跑", "从轻松慢跑开始，身体热起来后再提高速度。", 1, LEVEL_1, LEVEL_2),
        drill("shred_shuffle", "前跑与后退斜向滑步", "小幅屈髋屈膝，后退变向时膝与脚尖同向。", 2, LEVEL_1),
        drill("shred_carioca", "前跑与后退斜向交叉步（Carioca）", "交叉步控制髋部旋转，换向前放慢。", 2, LEVEL_2),
        drill("shred_skip", "前后弹跳步", "前进后退交替，脚下轻快，落地柔和。", 3, LEVEL_1),
        drill("shred_lateral_skip", "侧向弹跳步", "向两侧轻跳移动，躯干保持稳定。", 3, LEVEL_2),
        drill("shred_forward_hop", "单脚前后越线跳", "低幅度越线，屈髋屈膝缓冲，膝对准脚尖。", 4, LEVEL_1),
        drill("shred_lateral_hop", "单脚左右越线跳", "降低跳幅，先稳住单脚落地，再跳回。", 4, LEVEL_2),
        drill("shred_squat_jump", "双脚蹲跳与前向落地缓冲", "先练原地蹲跳，双脚轻落并屈髋屈膝；小幅前跳时保持膝对准脚尖。", 5, LEVEL_1),
        drill("shred_skater_jump", "横向滑冰跳与落地缓冲", "侧跳后用落地侧屈髋屈膝缓冲，稳住膝盖和骨盆。", 5, LEVEL_2),
        drill("shred_plank", "前臂平板", "肘在肩下，腹部保持张力并自然呼吸。", 6, LEVEL_1),
        drill("shred_single_leg_plank", "单脚平板", "从前臂平板交替抬脚，骨盆保持水平。", 6, LEVEL_2),
        drill("shred_side_plank", "前臂侧桥", "抬髋使躯干成直线，两侧交替。", 7, LEVEL_1),
        drill("shred_thread_plank", "穿针侧桥", "上侧手臂从躯干下方穿过，再转回，保持髋部高度。", 7, LEVEL_2),
        drill("shred_nordic", "北欧腿弯举", "由同伴固定脚踝，膝下垫软垫，逐渐增加向前下降的可控幅度。", 8, LEVEL_1, LEVEL_2),
        drill("shred_rotating_lunge", "前后行进弓步与转体", "前后行进时稳住前膝，到位再轻柔转体。", 9, LEVEL_1),
        drill("shred_knee_drive_lunge", "前后行进弓步抬膝举臂", "由支撑脚推起，抬膝与举臂协调，先找回平衡再迈步。", 9, LEVEL_2),
        drill("shred_multi_lunge", "多方向弓步", "向前、侧、后方向迈步，保持支撑膝对准脚尖。", 10, LEVEL_1),
        drill("shred_side_lunge", "侧弓步与手臂绕环", "侧移屈髋，稳住支撑膝，再做平稳绕臂。", 10, LEVEL_2),
        drill("shred_balance_turn", "单腿平衡转体传球", "保持支撑脚全掌着地，转体时维持膝髋对线。", 11, LEVEL_1, ball = true),
        drill("shred_balance_roll", "单腿平衡滚球", "稳住支撑腿，滚球时随球移动躯干，控制幅度。", 11, LEVEL_2, ball = true),
        drill("shred_balance_pass", "单腿浅蹲接抛球", "膝微屈，稳住单腿，接球后再回传。", 12, LEVEL_1, ball = true),
        drill("shred_balance_jump_catch", "单腿浅蹲传球与跳接", "先控制单腿浅蹲，再小幅跳接，落地后稳住再继续。", 12, LEVEL_2, ball = true),
    )

    val shooting = listOf(
        shooting("shooting_balance", 1, "下盘平衡", "双脚自然分开，屈髋屈膝，起跳前让重心落在两脚之间。"),
        shooting("shooting_u_shape", 2, "肘部内收与 U 型起手", "投篮手托在球下，辅助手轻扶球侧，让投篮肘位于球下方。"),
        shooting("shooting_release", 3, "高位出手与一体发力", "由脚下发力，经腿、髋、肩肘连贯传到手腕，在高点柔和拨球并保持随挥。"),
        shooting("shooting_elbow_correction", 4, "肘外翻纠偏", "从近筐开始观察肘和球的对线。若肘部明显外张，放慢起手，把肘移回球下。"),
    )

    private fun drill(
        id: String,
        title: String,
        cue: String,
        position: Int,
        vararg levels: WarmupLevel,
        ball: Boolean = false,
    ) = ExerciseEntity(
        id = id,
        name = title,
        kind = ExerciseKind.SHRED_WARMUP,
        equipment = if (ball) Equipment.BASKETBALL else Equipment.BODYWEIGHT,
        cue = cue,
        warmupPrescriptions = levels.map { WarmupPrescription(it, position) },
    )

    private fun shooting(id: String, position: Int, title: String, cue: String) = ExerciseEntity(
        id = id,
        name = title,
        kind = ExerciseKind.SHOOTING_DRILL,
        equipment = Equipment.BASKETBALL,
        cue = cue,
        drillPosition = position,
    )
}
