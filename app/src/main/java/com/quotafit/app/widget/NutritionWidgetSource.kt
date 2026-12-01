package com.quotafit.app.widget

import com.quotafit.app.data.local.dao.ProductDao
import com.quotafit.app.domain.usecase.GetNutritionTargetsUseCase
import com.quotafit.app.ui.viewmodels.food.sumNutrition
import com.quotafit.app.utils.DateUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.LocalDate
import kotlinx.datetime.toKotlinLocalDate
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/** Today's totals and goals for the widget, from the same data the dashboard uses. */
@Singleton
class NutritionWidgetSource @Inject constructor(
    private val productDao: ProductDao,
    private val getTargets: GetNutritionTargetsUseCase
) {
    fun modelFor(date: LocalDate, locale: Locale): Flow<NutritionWidgetModel> = combine(
        productDao.getMealLogsForDay(DateUtils.getStartOfDay(date.toKotlinLocalDate()), DateUtils.getEndOfDay(date.toKotlinLocalDate())),
        productDao.getAllProducts(),
        getTargets()
    ) { logs, products, targets ->
        NutritionWidgetMapper.map(sumNutrition(logs, products), targets, locale)
    }
}
