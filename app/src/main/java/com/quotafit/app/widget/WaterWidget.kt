package com.quotafit.app.widget

import android.content.Context
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.quotafit.app.R
import com.quotafit.app.ui.components.NutritionColors
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.time.ZonedDateTime

/** Home-screen widget, 2×1: today's water against the goal and a button that adds the selected volume. */
class WaterWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val source = widgetEntryPoint(context).waterSource()
        // Live for the whole session: update() only recomposes, it never calls provideGlance again.
        val models = WidgetUpdateTrigger.refreshes(WidgetUpdateTrigger.days { ZonedDateTime.now() }, source::modelFor)
        val initial = models.first()
        provideContent {
            GlanceTheme(colors = WidgetColors) { LiveWaterWidget(models, initial) }
        }
    }
}

/** The "+N" button: logs the selected volume for now without opening the app. */
class AddWaterAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        try {
            widgetEntryPoint(context).quickAddWater()(kotlin.time.Clock.System.now().toEpochMilliseconds())
        } catch (error: Exception) {
            // The database is closed while a backup is restored; nothing to add then.
            Log.w("WaterWidget", "Quick add failed", error)
        }
        WaterWidget().update(context, glanceId)
    }
}

/** Same water color as the dashboard card. */
private val WaterColor = fixed(NutritionColors.Protein)
private val WaterButtonColor = ColorProvider(
    day = NutritionColors.Protein.copy(alpha = 0.12f),
    night = NutritionColors.Protein.copy(alpha = 0.24f)
)

@Composable
private fun WaterWidgetContent(model: WaterWidgetModel) {
    val context = LocalContext.current
    val colors = GlanceTheme.colors
    val size = LocalSize.current
    // A 2×1 cell is 50–80 dp tall depending on the launcher; below ~64 dp one text line has to do.
    val compact = size.height < 64.dp
    val buttonHeight = if (compact) (size.height - 16.dp).coerceAtLeast(32.dp) else 44.dp
    Row(
        modifier = GlanceModifier.fillMaxSize()
            .appWidgetBackground()
            .cornerRadius(20.dp)
            .background(colors.surface)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .clickable(actionStartActivity(WidgetLaunch.waterIntent(context))),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = GlanceModifier.defaultWeight(), verticalAlignment = Alignment.CenterVertically) {
            if (size.height >= 84.dp) {
                Text(context.getString(R.string.water_widget_title), maxLines = 1,
                    style = TextStyle(color = colors.onSurfaceVariant, fontSize = 12.sp))
            }
            if (compact) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(model.consumed, maxLines = 1,
                        style = TextStyle(color = colors.onSurface, fontSize = 16.sp, fontWeight = FontWeight.Bold))
                    Text(context.getString(R.string.water_widget_goal, model.goal), maxLines = 1,
                        modifier = GlanceModifier.padding(start = 3.dp, bottom = 1.dp),
                        style = TextStyle(color = colors.onSurfaceVariant, fontSize = 11.sp))
                }
            } else {
                Text(model.consumed, maxLines = 1,
                    style = TextStyle(color = colors.onSurface, fontSize = 18.sp, fontWeight = FontWeight.Bold))
                Text(context.getString(R.string.water_widget_goal, model.goal), maxLines = 1,
                    style = TextStyle(color = colors.onSurfaceVariant, fontSize = 11.sp))
            }
            Spacer(GlanceModifier.height(4.dp))
            LinearProgressIndicator(progress = model.progress,
                modifier = GlanceModifier.fillMaxWidth().height(4.dp).cornerRadius(2.dp),
                color = WaterColor, backgroundColor = colors.surfaceVariant)
        }
        Spacer(GlanceModifier.width(8.dp))
        val description = context.getString(R.string.water_widget_add_description, model.quickAddMl)
        Box(
            modifier = GlanceModifier.height(buttonHeight)
                .cornerRadius(14.dp)
                .background(WaterButtonColor)
                .padding(horizontal = 10.dp)
                .semantics { contentDescription = description }
                .clickable(actionRunCallback<AddWaterAction>()),
            contentAlignment = Alignment.Center
        ) {
            Text(context.getString(R.string.water_widget_add, model.quickAddMl), maxLines = 1,
                style = TextStyle(color = WaterColor, fontSize = 14.sp, fontWeight = FontWeight.Bold))
        }
    }
}

/** Widget body for a running session: redraws on every new model, not only when the session starts. */
@Composable
internal fun LiveWaterWidget(models: Flow<WaterWidgetModel>, initial: WaterWidgetModel) {
    val model by models.collectAsState(initial)
    WaterWidgetContent(model)
}
