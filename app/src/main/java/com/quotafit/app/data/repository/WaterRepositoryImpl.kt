package com.quotafit.app.data.repository

import com.quotafit.app.data.local.dao.WaterLogDao
import com.quotafit.app.data.local.entity.WaterLogEntity
import com.quotafit.app.domain.repository.WaterRepository
import com.quotafit.app.utils.DateUtils
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class WaterRepositoryImpl @Inject constructor(
    private val waterLogDao: WaterLogDao
) : WaterRepository {

    override fun getWaterLogsForDay(timestamp: Long): Flow<List<WaterLogEntity>> {
        val date = DateUtils.toLocalDate(timestamp)
        val start = DateUtils.getStartOfDay(date)
        val end = DateUtils.getEndOfDay(date)
        return waterLogDao.getWaterLogsForDay(start, end)
    }

    override suspend fun getWaterLogById(id: Long): WaterLogEntity? {
        return waterLogDao.getWaterLogById(id)
    }

    override suspend fun insertWaterLog(waterLog: WaterLogEntity) {
        waterLogDao.insert(waterLog)
    }

    override suspend fun updateWaterLog(waterLog: WaterLogEntity) {
        waterLogDao.update(waterLog)
    }

    override suspend fun deleteWaterLog(waterLog: WaterLogEntity) {
        waterLogDao.delete(waterLog)
    }
}
