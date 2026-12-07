package com.atelier.court.ui.exercises

import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.atelier.court.data.local.*
import com.atelier.court.ui.EditStatus
import com.atelier.court.ui.components.*
import com.atelier.court.ui.components.atlas.*
import com.atelier.court.ui.theme.AtelierTheme
import java.math.BigDecimal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private enum class ExerciseFormTab(val label: String) { MOVEMENT("动作资料"), MEDIA("媒体与打点") }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ExerciseEditorSheet(
    draft: ExerciseEditorDraft,
    status: EditStatus,
    onDismiss: () -> Unit,
    onSave: (ExerciseEntity, List<ExerciseMediaEntity>) -> Unit,
    onArchive: (() -> Unit)? = null,
) {
    var tab by rememberSaveable(draft.id) { mutableStateOf(ExerciseFormTab.MOVEMENT) }
    var submitting by rememberSaveable(draft.id) { mutableStateOf(false) }
    var archive by rememberSaveable(draft.id) { mutableStateOf(false) }
    val validated by remember(draft) { derivedStateOf { draft.build() } }
    val error = validated.exceptionOrNull()?.message
    ModalBottomSheet(onDismissRequest = { if (!status.busy) onDismiss() }, containerColor = AtelierTheme.colors.paper,
        tonalElevation = 0.dp, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().imePadding().padding(horizontal = 20.dp).padding(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(if (draft.id.isEmpty()) "新建动作" else "编辑动作", style = AtelierTheme.typography.heading)
            LineTabs(ExerciseFormTab.entries, tab, { tab = it }, ExerciseFormTab::label)
            key(tab) {
                Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    when (tab) {
                        ExerciseFormTab.MOVEMENT -> ExerciseFields(draft)
                        ExerciseFormTab.MEDIA -> ExerciseMediaFields(draft)
                    }
                    if (onArchive != null) {
                        TextButton({ archive = true }, Modifier.heightIn(min = 48.dp), enabled = !status.busy) {
                            Text("归档动作")
                        }
                    }
                }
            }
            EditMessage(status, if (submitting) error else null)
            AtelierPrimaryButton({
                submitting = true
                validated.getOrNull()?.let { (exercise, resources) -> onSave(exercise, resources) }
            }, Modifier.fillMaxWidth(), enabled = !status.busy) { Text("保存动作") }
        }
    }
    if (archive && onArchive != null) {
        ConfirmAction("归档动作？", "该动作将在动作库和训练日隐藏。已保存的训练记录仍可查看。",
            "归档动作", status, { archive = false }, onArchive)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExerciseFields(draft: ExerciseEditorDraft) {
    GalleryField("动作名称", draft.name, { draft.name = it })
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        GalleryPicker("分类", draft.kind, ExerciseKind.entries, { it.label }, { draft.kind = it })
        GalleryPicker("器械", draft.equipment, Equipment.entries, { it.label }, { draft.equipment = it })
        GalleryPicker("梯队", draft.tier, listOf(null) + ScientificTier.entries, { it?.label ?: "未评级" }, { draft.tier = it })
    }
    ToggleRow("默认单侧执行", draft.unilateral) { draft.unilateral = it }
    if (draft.kind == ExerciseKind.SHRED_WARMUP) {
        WarmupLevel.entries.forEachIndexed { index, level ->
            ToggleRow("Level ${index + 1}", level in draft.levels) {
                draft.levels = if (it) draft.levels + level else draft.levels - level
            }
        }
    }
    GalleryField("核心发力要点", draft.cue, { draft.cue = it }, singleLine = false)
    GalleryField("常见错误与纠偏", draft.corrections, { draft.corrections = it }, singleLine = false)
    val highlights = MuscleHighlightSpec(draft.primary, draft.secondary)
    MuscleAtlasStage(highlights, MuscleAtlasAssetCatalog.resolvePreferredView(highlights), AtlasStageMode.COMPACT)
    AtlasMuscleLabels(highlights)
    var primary by rememberSaveable { mutableStateOf(true) }
    LineTabs(listOf(true, false), primary, { primary = it }, { if (it) "选主目标" else "选协同" })
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        val selected = if (primary) draft.primary else draft.secondary
        for (muscle in MuscleRegion.entries) {
            AtelierSecondaryButton({ draft.toggle(muscle, primary) }, selected = muscle in selected) {
                Text(MuscleAtlasAssetCatalog.label(muscle))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExerciseMediaFields(draft: ExerciseEditorDraft) {
    var selection by rememberSaveable { mutableIntStateOf(0) }
    val resource = draft.media.getOrNull(selection - 1)
    GalleryPicker("编辑", selection, (0..draft.media.size).toList(), { index ->
        if (index == 0) "动作节奏" else draft.media[index - 1].let { it.title.ifBlank { it.type.label } }
    }, { selection = it })
    if (resource == null) {
        PhaseFields(draft.phases)
    } else {
        key(resource) {
            MediaResourceFields(resource)
            TextButton({
                draft.media.remove(resource)
                selection = 0
            }, Modifier.heightIn(min = 48.dp)) { Text("移除此媒体") }
        }
    }
    AtelierSecondaryButton({
        draft.addMedia()
        selection = draft.media.size
    }) { Text("添加媒体资源") }
}

@Composable
private fun MediaResourceFields(resource: MediaDraft) {
    val context = LocalContext.current
    var pickerError by rememberSaveable { mutableStateOf<String?>(null) }
    val openVideo = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            pickerError = try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                resource.changeUri(uri.toString())
                null
            } catch (_: SecurityException) {
                "此文件来源无法授权长期读取，请从系统文件选择器换一个位置。"
            }
        }
    }
    LaunchedEffect(resource.type, resource.uri) {
        if (resource.type != MediaType.LOCAL_VIDEO || resource.uri.isBlank()) return@LaunchedEffect
        val uri = Uri.parse(resource.uri)
        if (uri.scheme != "content" && uri.scheme != "file") return@LaunchedEffect
        resource.durationMs = withContext(Dispatchers.IO) {
            runCatching {
                val metadata = MediaMetadataRetriever()
                try {
                    metadata.setDataSource(context, uri)
                    metadata.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
                        ?.takeIf { it > 0 }
                } finally {
                    metadata.release()
                }
            }.getOrNull()
        }
    }
    GalleryPicker("媒体类型", resource.type, MediaType.entries, { it.label }, { resource.changeType(it); pickerError = null })
    GalleryField("媒体名称", resource.title, { resource.title = it })
    when (resource.type) {
        MediaType.LOCAL_VIDEO -> {
            AtelierSecondaryButton({ openVideo.launch(arrayOf("video/*")) }) { Text("选择本地视频") }
            if (resource.uri.isNotBlank()) Text(resource.uri, style = AtelierTheme.typography.label)
            resource.durationMs?.let { Text("视频时长 ${BigDecimal.valueOf(it, 3).stripTrailingZeros().toPlainString()} 秒") }
            EditMessage(EditStatus(), pickerError)
        }
        MediaType.YOUTUBE_SEGMENT -> GalleryField("YouTube 链接或 ID", resource.uri, resource::changeUri)
        MediaType.EXTERNAL_URL -> GalleryField("外部参考链接", resource.uri, resource::changeUri)
        MediaType.MODEL_3D_GLB -> GalleryField("本地 .glb 路径", resource.uri, resource::changeUri)
    }
    if (resource.type == MediaType.LOCAL_VIDEO || resource.type == MediaType.YOUTUBE_SEGMENT) {
        PhaseFields(resource.phases, resource.durationMs)
    }
}

@Composable
private fun PhaseFields(draft: PhaseDraft, durationMs: Long? = null) {
    var unitError by remember { mutableStateOf(false) }
    val unit = if (draft.seconds) "秒" else "毫秒"
    val keyboard = if (draft.seconds) KeyboardType.Decimal else KeyboardType.Number
    LineTabs(listOf(false, true), draft.seconds,
        { unitError = !draft.changeUnit(it) }, { if (it) "按秒打点" else "按毫秒打点" })
    val error = runCatching { draft.build(durationMs) }.exceptionOrNull()?.message
    EditMessage(EditStatus(), if (unitError && error != null) "请修正时间点后再切换单位。" else error)
    for (row in draft.rows) {
        GalleryPaperCard(Modifier.fillMaxWidth()) {
            Text(row.phase.label, style = AtelierTheme.typography.heading)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GalleryField("开始 / $unit", row.start, { row.start = it; unitError = false },
                    Modifier.weight(1f), keyboardType = keyboard)
                GalleryField("结束 / $unit", row.end, { row.end = it; unitError = false },
                    Modifier.weight(1f), keyboardType = keyboard)
            }
            GalleryField("阶段要点", row.cue, { row.cue = it }, singleLine = false)
        }
    }
}
