package com.atelier.court.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.atelier.court.ui.EditStatus
import com.atelier.court.ui.theme.AtelierTheme

@Composable
internal fun PageTitle(title: String, onBack: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        if (onBack != null) TextButton(onBack, Modifier.heightIn(min = 48.dp)) { Text("‹ 返回") }
        Text(title, Modifier.semantics { heading() }.weight(1f), style = AtelierTheme.typography.heading)
    }
}

@Composable
internal fun <T> LineTabs(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: (T) -> String,
    modifier: Modifier = Modifier,
) {
    val colors = AtelierTheme.colors
    Row(modifier.fillMaxWidth().selectableGroup()) {
        for (option in options) {
            val active = selected == option
            Box(
                Modifier.weight(1f).heightIn(min = 48.dp).selectable(active, role = Role.Tab) { onSelect(option) },
                contentAlignment = Alignment.Center,
            ) {
                Text(label(option), Modifier.padding(horizontal = 3.dp, vertical = 8.dp),
                    color = if (active) colors.ink else colors.secondaryInk, style = AtelierTheme.typography.label)
                Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(if (active) 1.dp else 0.8.dp)
                    .background(if (active) colors.orange else colors.border))
            }
        }
    }
}

@Composable
internal fun GalleryField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text,
) {
    val colors = AtelierTheme.colors
    var focused by remember { mutableStateOf(false) }
    val shape = AtelierTheme.shapes.control
    BasicTextField(
        value = value, onValueChange = onChange,
        modifier = modifier.fillMaxWidth().semantics { contentDescription = label }
            .onFocusChanged { focused = it.isFocused },
        textStyle = AtelierTheme.typography.body.copy(color = colors.ink),
        cursorBrush = SolidColor(colors.orange), singleLine = singleLine,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        decorationBox = { input ->
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(label, style = AtelierTheme.typography.label, color = colors.secondaryInk)
                Box(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(shape).background(colors.paper)
                        .border(AtelierTheme.spacing.hairline, if (focused) colors.orange else colors.border, shape)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    contentAlignment = Alignment.CenterStart,
                ) { input() }
            }
        },
    )
}

@Composable
internal fun <T> GalleryPicker(
    title: String, current: T, options: List<T>, label: (T) -> String, onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier) {
        AtelierSecondaryButton({ expanded = true }) { Text("$title · ${label(current)} ▾") }
        DropdownMenu(expanded, { expanded = false }, containerColor = AtelierTheme.colors.paper, tonalElevation = 0.dp) {
            for (option in options) {
                DropdownMenuItem(
                    text = { Text(label(option), color = if (option == current) AtelierTheme.colors.orange else AtelierTheme.colors.ink) },
                    onClick = { expanded = false; onSelect(option) },
                )
            }
        }
    }
}

@Composable
internal fun TierMark(label: String, modifier: Modifier = Modifier) {
    val colors = AtelierTheme.colors
    val tint = if (label == "S+") colors.ochre else colors.secondaryInk
    Text(label, modifier.border(0.8.dp, tint, AtelierTheme.shapes.capsule).padding(horizontal = 7.dp, vertical = 2.dp),
        color = tint, style = AtelierTheme.typography.label)
}

@Composable
internal fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        Switch(checked, onChange, Modifier.semantics { contentDescription = label },
            colors = SwitchDefaults.colors(checkedTrackColor = AtelierTheme.colors.sage))
    }
}

@Composable
internal fun EditMessage(status: EditStatus, error: String? = null) {
    val message = error ?: status.error ?: if (status.busy) "正在保存…" else return
    Text(message, color = AtelierTheme.colors.ochre, style = AtelierTheme.typography.label)
}

@Composable
internal fun ConfirmAction(
    title: String,
    message: String,
    action: String,
    status: EditStatus,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = { if (!status.busy) onDismiss() },
        containerColor = AtelierTheme.colors.paper, tonalElevation = 0.dp,
        title = { Text(title) },
        text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { Text(message); EditMessage(status) } },
        dismissButton = { TextButton(onDismiss, enabled = !status.busy) { Text("取消") } },
        confirmButton = { AtelierPrimaryButton(onConfirm, enabled = !status.busy) { Text(action) } },
    )
}
