package com.quotafit.app.widget

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** Redraws the nutrition widget on every add, edit or delete of a food entry and at midnight. */
@Singleton
class NutritionWidgetUpdater @Inject constructor(
    @ApplicationContext private val context: Context,
    private val source: NutritionWidgetSource
) : LiveWidgetUpdater<NutritionWidgetModel>(context, "NutritionWidget") {
    override fun widget() = NutritionWidget()
    override fun modelFor(date: kotlinx.datetime.LocalDate) = source.modelFor(date, widgetLocale(context))
}

internal fun widgetLocale(context: Context) =
    context.resources.configuration.locales[0] ?: java.util.Locale.getDefault()
