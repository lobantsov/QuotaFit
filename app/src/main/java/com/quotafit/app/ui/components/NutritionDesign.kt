package com.quotafit.app.ui.components

import com.quotafit.shared.resources.*

import com.quotafit.app.utils.decimalSeparator
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quotafit.app.utils.NutritionFormat
import java.util.Locale

object NutritionColors {
    val Emerald = Color(0xFF10B981)
    val DeepGreen = Color(0xFF006C49)
    val Protein = Color(0xFF6366F1)
    val Fat = Color(0xFFF59E0B)
    val Carbs = Color(0xFFF97316)
    val Soft @Composable get() = MaterialTheme.colorScheme.surfaceContainerLow
    val Border @Composable get() = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
}

fun nutritionPercent(value: Double, target: Double): Int = NutritionFormat.percent(value, target)

/** Locale of the current UI configuration, used for decimal separators. */
@Composable
@ReadOnlyComposable
fun currentLocale(): Locale = LocalConfiguration.current.locales[0] ?: Locale.getDefault()

/** Protein, fat or carbs for display: one decimal ("12,3"). */
@Composable
@ReadOnlyComposable
fun macroText(grams: Double): String = NutritionFormat.macro(grams, currentLocale().decimalSeparator)

/** Energy for display: whole kilocalories. */
fun kcalText(value: Double): String = NutritionFormat.kcal(value)

@Composable
fun NutritionCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    if (onClick != null) Card(onClick = onClick, modifier = modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, NutritionColors.Border), colors = colors, elevation = CardDefaults.cardElevation(1.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp), content = content)
    } else Card(modifier = modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, NutritionColors.Border), colors = colors, elevation = CardDefaults.cardElevation(1.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp), content = content)
    }
}

@Composable
fun QuotaMark(modifier: Modifier = Modifier) {
    Canvas(modifier.size(30.dp)) {
        val stroke = size.width * 0.075f
        drawArc(NutritionColors.Emerald, 0f, 270f, false, style = Stroke(stroke, cap = StrokeCap.Round))
        drawCircle(NutritionColors.Emerald.copy(alpha = 0.12f), size.width * 0.32f)
        drawLine(NutritionColors.Emerald, Offset(size.width * 0.43f, size.height * 0.34f),
            Offset(size.width * 0.60f, size.height * 0.5f), stroke, StrokeCap.Round)
        drawLine(NutritionColors.Emerald, Offset(size.width * 0.60f, size.height * 0.5f),
            Offset(size.width * 0.43f, size.height * 0.66f), stroke, StrokeCap.Round)
        drawCircle(NutritionColors.Emerald, size.width * 0.06f, Offset(size.width * 0.7f, size.height * 0.7f))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NutritionTopBar(title: String, onBack: (() -> Unit)? = null, onProfile: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}) {
    TopAppBar(
        title = { Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1)
        } },
        navigationIcon = { if (onBack != null) IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(Res.string.action_back))
        } },
        actions = {
            actions()
            if (onProfile != null) FilledIconButton(onClick = onProfile,
                colors = IconButtonDefaults.filledIconButtonColors(containerColor = NutritionColors.DeepGreen, contentColor = Color.White)) {
                Icon(Icons.Default.PersonOutline, stringResource(Res.string.settings_title), Modifier.size(22.dp))
            }
            Spacer(Modifier.width(8.dp))
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
    )
}

@Composable
fun NutritionRing(progress: Float, color: Color, modifier: Modifier = Modifier, size: Dp = 74.dp,
    stroke: Dp = 6.dp, content: @Composable BoxScope.() -> Unit) {
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(progress = { progress.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxSize(),
            color = color, trackColor = color.copy(alpha = 0.12f), strokeWidth = stroke, strokeCap = StrokeCap.Round)
        content()
    }
}

@Composable
fun MacroPill(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(modifier, shape = CircleShape, color = color.copy(alpha = 0.10f)) {
        Text("$label: $value", color = color, fontSize = 11.sp, lineHeight = 15.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp), maxLines = 1)
    }
}

@Composable
fun MacroPills(protein: Double, fat: Double, carbs: Double) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        val grams = stringResource(Res.string.nutrition_grams)
        MacroPill(stringResource(Res.string.macro_protein_short), "${macroText(protein)}$grams", NutritionColors.Protein)
        MacroPill(stringResource(Res.string.macro_fat_short), "${macroText(fat)}$grams", NutritionColors.Fat)
        MacroPill(stringResource(Res.string.macro_carb_short), "${macroText(carbs)}$grams", NutritionColors.Carbs)
    }
}

@Composable
fun NutritionIcon(icon: ImageVector, tint: Color = MaterialTheme.colorScheme.onSurface, background: Color = NutritionColors.Soft) {
    Surface(shape = RoundedCornerShape(12.dp), color = background) {
        Icon(icon, null, tint = tint, modifier = Modifier.padding(10.dp).size(20.dp))
    }
}

@Composable
fun NutritionButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true,
    icon: ImageVector? = null) {
    Button(onClick = onClick, enabled = enabled, modifier = modifier.fillMaxWidth().heightIn(min = 52.dp),
        shape = RoundedCornerShape(15.dp), colors = ButtonDefaults.buttonColors(containerColor = NutritionColors.Emerald, contentColor = Color.White)) {
        if (icon != null) { Icon(icon, null, Modifier.size(19.dp)); Spacer(Modifier.width(8.dp)) }
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}
