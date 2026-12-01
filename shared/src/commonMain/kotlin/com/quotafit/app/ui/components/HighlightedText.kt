package com.quotafit.app.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle

@Composable
fun HighlightedText(
    text: String,
    query: String,
    style: TextStyle
) {
    if (query.isBlank()) {
        Text(text = text, style = style)
        return
    }

    val startIndex = text.indexOf(query, ignoreCase = true)
    if (startIndex >= 0) {
        val annotatedString = buildAnnotatedString {
            append(text.substring(0, startIndex))
            withStyle(style = SpanStyle(color = MaterialTheme.colorScheme.primary)) {
                append(text.substring(startIndex, startIndex + query.length))
            }
            append(text.substring(startIndex + query.length))
        }
        Text(text = annotatedString, style = style)
    } else {
        Text(text = text, style = style)
    }
}