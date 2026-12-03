@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package com.quotafit.app.ui.components

import com.quotafit.shared.resources.*
import org.jetbrains.compose.resources.StringResource

import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.quotafit.app.ui.selection.MultiSelection

/**
 * Top bar shown while selection mode is on: close, number of selected items and delete.
 * Delete asks for confirmation first; the system back gesture closes the mode.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SelectionTopBar(
    count: Int,
    onClose: () -> Unit,
    onConfirmDelete: () -> Unit,
    confirmText: String? = null,
    enabled: Boolean = true
) {
    var confirming by rememberSaveable { mutableStateOf(false) }
    BackHandler(onBack = onClose)
    TopAppBar(
        title = { Text(stringResource(Res.string.selection_count, count), style = MaterialTheme.typography.titleMedium) },
        navigationIcon = {
            IconButton(onClick = onClose) { Icon(Icons.Default.Close, stringResource(Res.string.selection_close)) }
        },
        actions = {
            IconButton(onClick = { confirming = true }, enabled = enabled && count > 0) {
                Icon(Icons.Default.Delete, stringResource(Res.string.selection_delete),
                    tint = if (enabled && count > 0) MaterialTheme.colorScheme.error else LocalContentColor.current)
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    )
    if (confirming) ConfirmDeleteDialog(
        confirmText ?: pluralStringResource(Res.plurals.selection_delete_confirmation, count, count),
        onConfirm = onConfirmDelete, onDismiss = { confirming = false })
}

/** Asks before deleting: [text] explains what goes, the red Delete button confirms. Both buttons close the dialog. */
@Composable
fun ConfirmDeleteDialog(
    text: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    title: String = stringResource(Res.string.action_delete)
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = {
            TextButton(onClick = { onDismiss(); onConfirm() }) {
                Text(stringResource(Res.string.action_delete), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) } }
    )
}

/**
 * Click handling for an item of a list with selection mode: a long press starts selecting,
 * taps toggle items while the mode is on and run [onClick] otherwise.
 */
@OptIn(ExperimentalFoundationApi::class)
fun <K> Modifier.selectionClickable(
    selection: MultiSelection<K>,
    key: K,
    enabled: Boolean = true,
    onClick: () -> Unit
): Modifier = composed {
    val haptics = LocalHapticFeedback.current
    val selected = selection.isSelected(key)
    val selectedLabel = stringResource(Res.string.selection_selected)
    val idleLabel = stringResource(Res.string.selection_not_selected)
    val active = selection.active
    this
        .semantics {
            if (active) {
                this.selected = selected
                stateDescription = if (selected) selectedLabel else idleLabel
            }
        }
        .combinedClickable(
            enabled = enabled,
            onClick = { if (!selection.onTap(key)) onClick() },
            onLongClick = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                selection.onLongPress(key)
            }
        )
}

/** Round mark at the start of a row while selection mode is on. */
@Composable
fun SelectionMark(selected: Boolean, modifier: Modifier = Modifier, size: Dp = 24.dp) {
    Icon(
        if (selected) Icons.Default.CheckCircle else Icons.Outlined.Circle,
        contentDescription = null,
        tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
        modifier = modifier.size(size)
    )
}

/** Border for a selected card; null keeps the card's own border. */
@Composable
fun selectionBorder(selected: Boolean, fallback: BorderStroke? = null): BorderStroke? =
    if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else fallback

/** Soft tint behind a selected row or card. */
@Composable
fun selectionTint(selected: Boolean, fallback: Color): Color =
    if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f) else fallback
