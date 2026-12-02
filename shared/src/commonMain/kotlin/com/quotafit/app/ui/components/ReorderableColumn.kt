package com.quotafit.app.ui.components

import com.quotafit.shared.resources.*

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import org.jetbrains.compose.resources.stringResource

/**
 * Rows that can be put in another order by dragging their handle. The dragged row follows the finger
 * and its neighbours make room; [onMove] gets the old and the new place when the finger lifts.
 * [row] receives the modifier to put on its drag handle (see [DragHandle]).
 */
@Composable
fun <T> ReorderableColumn(
    items: List<T>,
    key: (T) -> Any,
    onMove: (from: Int, to: Int) -> Unit,
    row: @Composable (item: T, index: Int, handle: Modifier) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    var order by remember { mutableStateOf(items) }
    var dragged by remember { mutableStateOf<Any?>(null) }
    var offset by remember { mutableFloatStateOf(0f) }
    var startIndex by remember { mutableIntStateOf(-1) }
    val heights = remember { mutableStateMapOf<Any, Int>() }
    // A dropped order stays until the new list arrives (it may come back from storage a moment later).
    var synced by remember { mutableStateOf(items) }
    if (dragged == null && items !== synced) { order = items; synced = items }
    val currentOnMove by rememberUpdatedState(onMove)

    Column {
        order.forEachIndexed { index, item ->
            val itemKey = key(item)
            key(itemKey) {
                val isDragged = dragged == itemKey
                val handle = Modifier.pointerInput(itemKey) {
                    detectDragGestures(
                        onDragStart = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            dragged = itemKey
                            offset = 0f
                            startIndex = order.indexOfFirst { key(it) == itemKey }
                        },
                        onDrag = { change, amount ->
                            change.consume()
                            offset += amount.y
                            val at = order.indexOfFirst { key(it) == itemKey }
                            val next = order.getOrNull(at + 1)?.let { heights[key(it)] }
                            val previous = order.getOrNull(at - 1)?.let { heights[key(it)] }
                            if (next != null && offset > next / 2f) {
                                order = order.toMutableList().apply { add(at + 1, removeAt(at)) }
                                offset -= next
                            } else if (previous != null && offset < -previous / 2f) {
                                order = order.toMutableList().apply { add(at - 1, removeAt(at)) }
                                offset += previous
                            }
                        },
                        onDragEnd = {
                            val to = order.indexOfFirst { key(it) == itemKey }
                            val from = startIndex
                            dragged = null
                            offset = 0f
                            if (from >= 0 && to >= 0 && from != to) currentOnMove(from, to)
                        },
                        onDragCancel = { dragged = null; offset = 0f; order = items }
                    )
                }
                Box(
                    Modifier.onSizeChanged { heights[itemKey] = it.height }
                        .zIndex(if (isDragged) 1f else 0f)
                        .graphicsLayer {
                            translationY = if (isDragged) offset else 0f
                            if (isDragged) { shadowElevation = 12f; scaleX = 1.02f; scaleY = 1.02f }
                        }
                        .background(MaterialTheme.colorScheme.surface)
                ) { row(item, index, handle) }
            }
        }
    }
}

/** The grip icon a row is dragged by. */
@Composable
fun DragHandle(modifier: Modifier) {
    Icon(Icons.Default.DragHandle, stringResource(Res.string.reorder_handle),
        tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = modifier.padding(4.dp).size(22.dp))
}
