package com.atelier.court.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.atelier.court.ui.theme.AtelierTheme
import com.atelier.court.ui.components.MuscleRegion as Region

enum class MuscleMapVariant { COMPACT, FULL }

@Composable
fun AnatomicalMuscleMap(
    highlights: MuscleHighlightSpec,
    modifier: Modifier = Modifier,
    variant: MuscleMapVariant = MuscleMapVariant.FULL,
    description: String = "人体肌群正背视图",
) {
    val colors = AtelierTheme.colors
    val full = variant == MuscleMapVariant.FULL
    Column(modifier.semantics { contentDescription = description }, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(if (full) 12.dp else 6.dp, Alignment.CenterHorizontally)) {
            for (view in AnatomicalView.entries) {
                val panel = if (full) Modifier.weight(1f) else Modifier.size(width = 55.dp, height = 112.dp)
                Column(panel, horizontalAlignment = Alignment.CenterHorizontally) {
                    if (full) SectionEyebrow(view.name)
                    Figure(view, highlights, Modifier.fillMaxWidth().aspectRatio(if (full) 0.66f else 0.5f))
                }
            }
        }
        if (full) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterHorizontally)) {
                Legend("主目标", colors.orange)
                Legend("协同肌群", colors.orangeTint)
            }
        }
    }
}

@Composable
private fun Legend(label: String, color: Color) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).background(color))
        Text(label, color = AtelierTheme.colors.secondaryInk, style = AtelierTheme.typography.label)
    }
}

@Composable
private fun Figure(view: AnatomicalView, highlights: MuscleHighlightSpec, modifier: Modifier) {
    val colors = AtelierTheme.colors
    val silhouette = remember { PathParser().parsePathString(Silhouette).toPath() }
    val regions = remember(view) {
        val panel = if (view == AnatomicalView.ANTERIOR) Anterior else Posterior
        (Common + panel).map { (region, outline) -> region to PathParser().parsePathString(outline).toPath() }
    }
    Canvas(modifier) {
        val unit = minOf(size.width / 100f, size.height / 210f)
        if (unit <= 0f) return@Canvas
        val origin = Offset((size.width - 100f * unit) / 2f, (size.height - 210f * unit) / 2f)
        val seam = (0.55.dp.toPx() / unit).coerceIn(0.42f, 1.15f)
        withTransform({
            translate(origin.x, origin.y)
            scale(unit, unit, Offset.Zero)
        }) {
            drawPath(silhouette, colors.stone)
            drawPath(silhouette, colors.border, style = Stroke(seam))
            repeat(2) { side ->
                scale(if (side == 0) 1f else -1f, 1f, Offset(50f, 0f)) {
                    regions.forEach { (region, outline) ->
                        val main = region in highlights.primary
                        val secondary = !main && region in highlights.secondary
                        if (main || secondary) {
                            drawPath(outline, if (main) colors.orange else colors.orangeTint)
                        }
                        val outlineColor = when {
                            main -> colors.ochre.copy(alpha = 0.72f)
                            secondary -> colors.orange.copy(alpha = 0.57f)
                            else -> colors.border
                        }
                        drawPath(outline, outlineColor, style = Stroke(seam))
                    }
                }
            }
        }
    }
}

private const val Silhouette = "M 50 4 C 62 4 64 17 60 26 L 57 32 L 57 36 C 68 40 80 39 83 53 " +
    "L 86 77 L 90 95 L 96 116 Q 95 122 91 120 L 83 106 L 77 94 L 71 73 " +
    "Q 65 89 71 103 Q 76 120 71 139 L 68 151 Q 73 163 68 178 L 65 193 L 71 202 " +
    "Q 70 207 58 205 L 55 197 L 54 177 L 52 157 L 50 127 L 48 157 L 46 177 L 45 197 " +
    "L 42 205 Q 30 207 29 202 L 35 193 L 32 178 Q 27 163 32 151 L 29 139 Q 24 120 29 103 " +
    "Q 35 89 29 73 L 23 94 L 17 106 L 9 120 Q 5 122 4 116 L 10 95 L 14 77 L 17 53 " +
    "C 20 39 32 40 43 36 L 43 32 L 40 26 C 36 17 38 4 50 4 Z"

private val Common = listOf(
    Region.NECK to "M 44 31 Q 46 34 49 34 L 49 44 L 44 39 Z",
    Region.LATERAL_DELTOIDS to "M 21 47 Q 17 52 16 63 Q 19 64 22 68 L 25 55 Q 24 49 21 47 Z",
    Region.FOREARMS to "M 15 84 Q 18 88 23 87 Q 22 96 17 104 L 11 114 L 8 112 Q 13 94 15 84 Z",
)

private val Anterior = listOf(
    Region.ANTERIOR_DELTOIDS to "M 23 46 Q 27 43 33 43 Q 29 49 26 58 L 24 64 L 23 57 Q 26 51 23 46 Z",
    Region.PECTORALS to "M 34 45 Q 40 45 49 49 L 49 64 Q 42 67 31 60 Q 31 52 34 45 Z",
    Region.BICEPS to "M 24 65 Q 29 65 28 72 L 24 84 Q 20 86 17 82 Q 18 74 24 65 Z",
    Region.RECTUS_ABDOMINIS to "M 40 67 Q 44 68 49 66 L 49 103 Q 46 107 43 104 Q 39 96 40 67 Z",
    Region.OBLIQUES to "M 32 63 L 38 68 Q 36 86 42 103 Q 35 100 31 96 Q 35 77 32 63 Z",
    Region.QUADRICEPS to "M 30 106 Q 39 108 42 114 Q 40 129 44 146 Q 40 153 34 146 Q 26 125 30 106 Z",
    Region.ADDUCTORS to "M 43 113 L 48 120 L 46 143 Q 42 135 43 113 Z",
    Region.TIBIALIS_ANTERIOR to "M 36 154 Q 39 152 42 156 Q 43 167 42 186 L 40 193 Q 38 184 37 170 Z",
)

private val Posterior = listOf(
    Region.POSTERIOR_DELTOIDS to "M 24 45 Q 31 42 37 43 Q 33 51 27 59 L 25 62 Q 26 51 24 45 Z",
    Region.TRICEPS to "M 24 63 Q 29 64 28 71 L 24 84 Q 22 87 17 82 Q 18 71 24 63 Z",
    Region.UPPER_BACK to "M 49 36 L 49 76 Q 42 70 40 61 L 31 56 Q 35 51 39 43 Z",
    Region.LATISSIMUS to "M 29 60 L 40 65 Q 43 72 47 77 L 44 92 Q 37 89 34 81 Q 32 69 29 60 Z",
    Region.LOWER_BACK to "M 47 81 L 49 79 L 49 103 L 43 100 Q 46 90 47 81 Z",
    Region.ABDUCTORS to "M 31 97 Q 36 97 40 101 Q 33 105 29 111 Z",
    Region.GLUTES to "M 30 112 Q 38 101 47 104 L 49 118 Q 43 125 36 123 Q 30 121 30 112 Z",
    Region.HAMSTRINGS to "M 30 124 Q 38 129 46 123 L 45 142 Q 39 153 34 146 Q 30 138 30 124 Z",
    Region.CALVES to "M 35 153 Q 40 150 43 157 Q 44 163 42 174 L 39 186 Q 34 180 33 169 Q 32 159 35 153 Z",
)
