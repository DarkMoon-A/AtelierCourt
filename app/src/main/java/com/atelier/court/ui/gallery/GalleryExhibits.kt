package com.atelier.court.ui.gallery

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.atelier.court.data.local.DemoPhase
import com.atelier.court.data.local.DemoPhaseSegment
import com.atelier.court.data.local.MediaTopic
import com.atelier.court.data.local.ProteinSlot
import com.atelier.court.data.local.ScientificTier
import com.atelier.court.data.seed.MediaSeeds
import com.atelier.court.data.seed.ProgressSeeds
import com.atelier.court.data.seed.StrengthSeeds
import com.atelier.court.ui.components.AnatomicalMuscleMap
import com.atelier.court.ui.components.ArtisticMedalEmblem
import com.atelier.court.ui.components.AtelierIcons
import com.atelier.court.ui.components.AtelierSecondaryButton
import com.atelier.court.ui.components.DemoChoice
import com.atelier.court.ui.components.ExerciseDemoViewer
import com.atelier.court.ui.components.MuscleMapVariant
import com.atelier.court.ui.components.MuscleRegionMapper
import com.atelier.court.ui.components.OneHandStepper
import com.atelier.court.ui.components.ProteinTrackingBar
import com.atelier.court.ui.components.RewardSwipeRedeemBar
import com.atelier.court.ui.theme.AtelierTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun MedalsExhibit() {
    var unlockedMask by rememberSaveable { mutableIntStateOf(0) }
    val colors = AtelierTheme.colors
    val shape = AtelierTheme.shapes.control
    val type = AtelierTheme.typography
    GalleryExhibit("TROPHY ARCHIVE", "几何勋章") {
        Text("点按印章切换解锁状态。", style = type.body, color = colors.secondaryInk)
        ProgressSeeds.medals.chunked(3).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                row.forEach { medal ->
                    val bit = 1 shl medal.emblem.ordinal
                    val unlocked = unlockedMask and bit != 0
                    Column(
                        Modifier.weight(1f).heightIn(min = 48.dp).clip(shape)
                            .background(colors.paper)
                            .border(AtelierTheme.spacing.hairline, colors.border, shape)
                            .toggleable(unlocked, role = Role.Checkbox) { unlockedMask = unlockedMask xor bit }
                            .padding(horizontal = 3.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        ArtisticMedalEmblem(medal.emblem, unlocked, Modifier.size(60.dp))
                        Text(medal.name, style = type.label, textAlign = TextAlign.Center)
                        Text("NO. ${medal.archiveNumber.toString().padStart(3, '0')}",
                            style = type.eyebrow, color = colors.secondaryInk, textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
}

private val MuscleExamples = listOf(
    "leg_press" to "腿举", "seated_leg_curl" to "腿弯举",
    "chest_supported_row" to "胸托划船", "neutral_lat_pulldown" to "高位下拉",
    "barbell_bench_press" to "平板卧推", "lateral_raise" to "侧平举",
)

@Composable
internal fun MuscleExhibit() {
    var selected by rememberSaveable { mutableIntStateOf(0) }
    var variant by rememberSaveable { mutableStateOf(MuscleMapVariant.FULL) }
    val exercise = remember(selected) { StrengthSeeds.exercises.first { it.id == MuscleExamples[selected].first } }
    val spec = remember(exercise) { MuscleRegionMapper.fromLabels(exercise.muscles) }
    GalleryExhibit("ATLAS OF MOVEMENT", "正背肌群图", gilded = exercise.tier == ScientificTier.S_PLUS) {
        MuscleExamples.chunked(3).forEachIndexed { row, entries ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                entries.forEachIndexed { column, (_, name) ->
                    val index = row * 3 + column
                    DemoChoice(name, selected == index, { selected = index }, Modifier.weight(1f))
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            DemoChoice("Full", variant == MuscleMapVariant.FULL, { variant = MuscleMapVariant.FULL }, Modifier.weight(1f))
            DemoChoice("Compact", variant == MuscleMapVariant.COMPACT, { variant = MuscleMapVariant.COMPACT }, Modifier.weight(1f))
        }
        AnatomicalMuscleMap(spec, Modifier.fillMaxWidth(), variant, "${exercise.name}的正背面肌群分布")
        val label = if (exercise.tier == ScientificTier.S_PLUS) "S+ · " else ""
        Text("$label${exercise.muscles.joinToString(" · ")}", style = AtelierTheme.typography.body)
    }
}

private val SampleVideo = Uri.parse("asset:///phase3_tempo.mp4")
private val SampleVideoPhases = listOf(
    DemoPhaseSegment(DemoPhase.SETUP, "定位", 0, 1_000),
    DemoPhaseSegment(DemoPhase.ECCENTRIC, "离心", 1_000, 4_000),
    DemoPhaseSegment(DemoPhase.STRETCH, "拉伸", 4_000, 5_000),
    DemoPhaseSegment(DemoPhase.CONCENTRIC, "向心", 5_000, 6_000),
)

@Composable
internal fun MediaExhibit() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val shooting = remember { MediaSeeds.youtube.first { it.topic == MediaTopic.SHOOTING } }
    var selectedVideo by remember { mutableStateOf<Uri?>(null) }
    var modelPath by remember { mutableStateOf<String?>(null) }
    var modelInvalid by remember { mutableStateOf(false) }
    val openVideo = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) selectedVideo = uri
    }
    val openModel = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) scope.launch {
            val hasGlbHeader = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        "glTF".all { input.read() == it.code }
                    } == true
                }.getOrDefault(false)
            }
            modelInvalid = !hasGlbHeader
            if (hasGlbHeader) modelPath = uri.toString()
        }
    }
    GalleryExhibit("MOTION STUDIO", "动作节奏与分段") {
        ExerciseDemoViewer(
            youtubeId = shooting.videoId,
            youtubeChapters = shooting.chapters,
            localVideo = selectedVideo ?: SampleVideo,
            localPhases = if (selectedVideo == null) SampleVideoPhases else emptyList(),
            onSelectLocalVideo = { openVideo.launch("video/*") },
            modelPath = modelPath,
            onSelectModel = { openModel.launch("*/*") },
        )
        if (selectedVideo != null) {
            TextButton({ selectedVideo = null }) { Text("恢复内置样片", color = AtelierTheme.colors.ink) }
        }
        if (modelInvalid) Text("所选文件无法读取为 GLB。", style = AtelierTheme.typography.body, color = AtelierTheme.colors.ochre)
    }
}

@Composable
internal fun TrainingControlsExhibit() {
    val colors = AtelierTheme.colors
    val type = AtelierTheme.typography
    var weight by rememberSaveable { mutableDoubleStateOf(42.5) }
    var reps by rememberSaveable { mutableDoubleStateOf(8.0) }
    var proteinMask by rememberSaveable { mutableIntStateOf(0) }
    val slots = ProteinSlot.entries.filter { proteinMask and (1 shl it.ordinal) != 0 }.toSet()
    val reward = ProgressSeeds.rewards.first()
    var sparks by rememberSaveable { mutableIntStateOf(reward.cost + 5) }
    var redeemed by rememberSaveable { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(AtelierTheme.spacing.section)) {
        GalleryExhibit("TRAINING CONTROLS", "训练控件") {
            Text("重量", style = type.label, color = colors.secondaryInk)
            OneHandStepper(weight, { weight = it }, "kg", 2.5, 0.0..200.0, "重量")
            Text("次数", style = type.label, color = colors.secondaryInk)
            OneHandStepper(reps, { reps = it }, "次", 1.0, 1.0..30.0, "次数")
        }
        GalleryExhibit("PROTEIN CHECK-IN", "蛋白打卡") {
            ProteinTrackingBar(slots, { proteinMask = proteinMask xor (1 shl it.ordinal) })
        }
        GalleryExhibit("REWARD REDEMPTION", reward.name) {
            Text("可用 $sparks 刻点", style = type.label, color = colors.secondaryInk)
            RewardSwipeRedeemBar(sparks, reward.cost, redeemed, {
                if (!redeemed && sparks >= reward.cost) {
                    sparks -= reward.cost
                    redeemed = true
                }
            })
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                AtelierSecondaryButton({
                    redeemed = false
                    sparks = reward.cost + 5
                }, Modifier.weight(1f)) {
                    Icon(AtelierIcons.Reset, null)
                    Text(" 重置")
                }
                AtelierSecondaryButton({
                    redeemed = false
                    sparks = reward.cost / 2
                }, Modifier.weight(1f)) {
                    Text("刻点不足")
                }
            }
        }
    }
}
