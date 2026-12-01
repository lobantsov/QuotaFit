package com.quotafit.app.ui.components

import com.quotafit.shared.resources.*

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** A bounded reveal gesture: dragging never deletes the record by itself. */
@Composable
fun SwipeRevealDelete(
    revealed: Boolean,
    onRevealedChange: (Boolean) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val distance = with(LocalDensity.current) { 104.dp.toPx() }
    val flingThreshold = with(LocalDensity.current) { 600.dp.toPx() }
    var offset by remember { mutableFloatStateOf(0f) }
    var dragging by remember { mutableStateOf(false) }
    val label = stringResource(Res.string.action_delete)

    LaunchedEffect(revealed, dragging, enabled, distance) {
        if (!dragging) animate(offset, if (revealed && enabled) -distance else 0f,
            animationSpec = tween(180)) { value, _ -> offset = value }
    }

    Box(modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
        .semantics {
            if (enabled) customActions = listOf(CustomAccessibilityAction(label) { onDelete(); true })
        }
        .draggable(
            orientation = Orientation.Horizontal,
            enabled = enabled,
            state = rememberDraggableState { delta -> offset = (offset + delta).coerceIn(-distance, 0f) },
            onDragStarted = { dragging = true; onRevealedChange(false) },
            onDragStopped = { velocity ->
                val open = when {
                    velocity < -flingThreshold -> true
                    velocity > flingThreshold -> false
                    else -> offset < -distance * 0.4f
                }
                onRevealedChange(open)
                dragging = false
            }
        )) {
        if (offset < -1f) {
            Box(Modifier.matchParentSize(), contentAlignment = Alignment.CenterEnd) {
                Surface(onClick = onDelete, enabled = enabled, shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.error, contentColor = MaterialTheme.colorScheme.onError,
                    modifier = Modifier.width(94.dp).fillMaxHeight()) {
                    Box(Modifier.padding(8.dp), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Delete, contentDescription = label, modifier = Modifier.size(24.dp))
                    }
                }
            }
        }
        Box(Modifier.offset { IntOffset(offset.roundToInt(), 0) }) { content() }
    }
}

@Composable
fun ConfirmSwipeDelete(
    revealed: Boolean,
    onRevealedChange: (Boolean) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    var confirming by remember { mutableStateOf(false) }
    SwipeRevealDelete(revealed, onRevealedChange, { confirming = true }, modifier, content = content)
    if (confirming) AlertDialog(
        onDismissRequest = { confirming = false },
        title = { Text(stringResource(Res.string.action_delete)) },
        text = { Text(stringResource(Res.string.delete_record_confirmation)) },
        confirmButton = { TextButton(onClick = {
            confirming = false
            onRevealedChange(false)
            onDelete()
        }) { Text(stringResource(Res.string.action_delete), color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton(onClick = { confirming = false }) { Text(stringResource(Res.string.action_cancel)) } }
    )
}
