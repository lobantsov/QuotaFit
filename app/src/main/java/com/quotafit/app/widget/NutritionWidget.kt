package com.quotafit.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalContext
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.material3.ColorProviders
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider as GlanceColor
import com.quotafit.app.R
import com.quotafit.app.ui.components.NutritionColors
import com.quotafit.app.ui.theme.DarkColorScheme
import com.quotafit.app.ui.theme.LightColorScheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.time.ZonedDateTime

/** Home-screen widget: today's kcal, protein, fat and carbs against the goals. */
class NutritionWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val source = widgetEntryPoint(context).source()
        val locale = widgetLocale(context)
        // Live for the whole session: update() only recomposes, it never calls provideGlance again.
        val models = WidgetUpdateTrigger.refreshes(WidgetUpdateTrigger.days { ZonedDateTime.now() }) { date ->
            source.modelFor(date, locale)
        }
        val initial = models.first()
        provideContent {
            GlanceTheme(colors = WidgetColors) { LiveNutritionWidget(models, initial) }
        }
    }
}

internal val WidgetColors = ColorProviders(light = LightColorScheme, dark = DarkColorScheme)

internal fun fixed(color: Color) = ColorProvider(day = color, night = color)

@Composable
private fun NutritionWidgetContent(model: NutritionWidgetModel) {
    val context = LocalContext.current
    val colors = GlanceTheme.colors
    Column(
        modifier = GlanceModifier.fillMaxSize()
            .appWidgetBackground()
            .cornerRadius(24.dp)
            .background(colors.surface)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .clickable(actionStartActivity(WidgetLaunch.addFoodIntent(context))),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(context.getString(R.string.widget_today), modifier = GlanceModifier.defaultWeight(),
                style = TextStyle(color = colors.onSurfaceVariant, fontSize = 13.sp))
            Text(context.getString(R.string.widget_add_food),
                style = TextStyle(color = colors.primary, fontSize = 13.sp, fontWeight = FontWeight.Medium))
        }
        Spacer(GlanceModifier.height(4.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(model.calories.consumed,
                style = TextStyle(color = colors.onSurface, fontSize = 24.sp, fontWeight = FontWeight.Bold))
            Text(context.getString(R.string.widget_kcal_goal, model.calories.goal),
                modifier = GlanceModifier.padding(start = 6.dp, bottom = 3.dp),
                style = TextStyle(color = colors.onSurfaceVariant, fontSize = 13.sp))
        }
        Spacer(GlanceModifier.height(6.dp))
        Bar(model.calories.progress, colors.primary, GlanceModifier.fillMaxWidth().height(6.dp))
        Spacer(GlanceModifier.height(12.dp))
        Row(modifier = GlanceModifier.fillMaxWidth()) {
            Macro(context.getString(R.string.widget_protein), model.protein, fixed(NutritionColors.Protein),
                GlanceModifier.defaultWeight())
            Spacer(GlanceModifier.width(10.dp))
            Macro(context.getString(R.string.widget_fat), model.fat, fixed(NutritionColors.Fat),
                GlanceModifier.defaultWeight())
            Spacer(GlanceModifier.width(10.dp))
            Macro(context.getString(R.string.widget_carbs), model.carbs, fixed(NutritionColors.Carbs),
                GlanceModifier.defaultWeight())
        }
    }
}

@Composable
private fun Macro(label: String, value: WidgetValue, color: GlanceColor, modifier: GlanceModifier) {
    val context = LocalContext.current
    val colors = GlanceTheme.colors
    Column(modifier = modifier) {
        Text(label, maxLines = 1, style = TextStyle(color = colors.onSurfaceVariant, fontSize = 12.sp))
        Text(context.getString(R.string.widget_macro_value, value.consumed, value.goal), maxLines = 1,
            style = TextStyle(color = colors.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Medium))
        Spacer(GlanceModifier.height(4.dp))
        Bar(value.progress, color, GlanceModifier.fillMaxWidth().height(4.dp))
    }
}

@Composable
private fun Bar(progress: Float, color: GlanceColor, modifier: GlanceModifier) {
    LinearProgressIndicator(progress = progress, modifier = modifier.cornerRadius(3.dp),
        color = color, backgroundColor = GlanceTheme.colors.surfaceVariant)
}

/** Widget body for a running session: redraws on every new model, not only when the session starts. */
@Composable
internal fun LiveNutritionWidget(models: Flow<NutritionWidgetModel>, initial: NutritionWidgetModel) {
    val model by models.collectAsState(initial)
    NutritionWidgetContent(model)
}
