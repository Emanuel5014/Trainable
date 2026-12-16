package com.emanuel5014.trainable.data.repository

import com.emanuel5014.trainable.domain.exercise.EquipmentFilter
import com.emanuel5014.trainable.data.local.dao.AnalyticsDao
import com.emanuel5014.trainable.data.local.dao.CategoryVolumeRow
import com.emanuel5014.trainable.data.local.dao.ConsistencyRow
import com.emanuel5014.trainable.data.local.dao.DailyVolume
import com.emanuel5014.trainable.data.local.dao.ExerciseProgressRow
import com.emanuel5014.trainable.data.local.dao.PeriodExerciseRow
import com.emanuel5014.trainable.data.local.dao.PeriodMetrics
import com.emanuel5014.trainable.data.local.dao.PersonalBestRow
import com.emanuel5014.trainable.data.local.dao.SessionBestWeight
import com.emanuel5014.trainable.data.local.dao.TrainedExerciseRow
import com.emanuel5014.trainable.data.local.dao.WeightLogDao
import com.emanuel5014.trainable.data.local.entity.WeightLogEntity
import kotlinx.coroutines.flow.Flow

class AnalyticsRepository(
    private val analyticsDao: AnalyticsDao,
    private val weightLogDao: WeightLogDao
) {
    fun getTotalVolume(): Flow<Float?> = analyticsDao.getTotalVolume()

    fun getTotalVolumeSince(startDate: Long): Flow<Float?> = analyticsDao.getTotalVolumeSince(startDate)
    
    fun getVolumeHistory(startDate: Long): Flow<List<DailyVolume>> = 
        analyticsDao.getVolumeHistory(startDate)

    fun getVolumeHistoryForPlan(planId: Int, startDate: Long): Flow<List<DailyVolume>> =
        analyticsDao.getVolumeHistoryForPlan(planId, startDate)

    fun getAllPersonalBests(): Flow<List<PersonalBestRow>> = analyticsDao.getAllPersonalBests()

    fun getMostTrainedWeightedExercise(startDate: Long): Flow<TrainedExerciseRow?> =
        analyticsDao.getMostTrainedWeightedExercise(startDate)

    fun getRecentBestWeights(exerciseId: Int, limit: Int): Flow<List<SessionBestWeight>> =
        analyticsDao.getRecentBestWeights(exerciseId, limit)

    /** [includeDeload]: deload workouts count as days trained (the "counts for the weekly goal" setting). */
    fun getConsistency(planId: Int, startDate: Long, includeDeload: Boolean = true): Flow<ConsistencyRow?> =
        analyticsDao.getConsistency(planId, startDate, includeDeload)

    fun getStrengthIndex(startDate: Long): Flow<Float?> {
        val previousStartDate = startDate - 30L * 24 * 60 * 60 * 1000
        return analyticsDao.getStrengthIndex(startDate, previousStartDate)
    }

    fun getVolumeByCategory(startDate: Long): Flow<List<CategoryVolumeRow>> =
        analyticsDao.getVolumeByCategory(startDate)

    fun getPersonalBestForExercise(exerciseId: Int): Flow<Float?> = 
        analyticsDao.getPersonalBest(exerciseId)

    fun getExerciseProgressHistory(exerciseId: Int, startDate: Long, equipment: EquipmentFilter = EquipmentFilter.All) =
        if (equipment == EquipmentFilter.All) analyticsDao.getExerciseProgressHistory(exerciseId, startDate)
        else analyticsDao.getExerciseProgressHistoryOn(exerciseId, startDate, equipment.sqlMode, equipment.sqlEquipmentId)

    fun getExerciseProgressSince(startDate: Long): Flow<List<ExerciseProgressRow>> =
        analyticsDao.getExerciseProgressSince(startDate)

    fun getPeriodMetrics(startDate: Long, endDate: Long, includeDeload: Boolean = true): Flow<PeriodMetrics> =
        analyticsDao.getPeriodMetrics(startDate, endDate, includeDeload)

    fun getPeriodExerciseBreakdown(startDate: Long, endDate: Long): Flow<List<PeriodExerciseRow>> =
        analyticsDao.getPeriodExerciseBreakdown(startDate, endDate)

    fun getTrainingDays(startDate: Long, endDate: Long, includeDeload: Boolean = true): Flow<Int> =
        analyticsDao.getTrainingDays(startDate, endDate, includeDeload)

    fun getWeightHistory(startDate: Long): Flow<List<WeightLogEntity>> =
        weightLogDao.getWeightHistory(startDate)

    suspend fun addWeightLog(userId: Int, peso: Float, timestamp: Long) {
        weightLogDao.insertWeight(
            WeightLogEntity(
                userId = userId,
                pesoCorporeo = peso,
                timestamp = timestamp
            )
        )
    }

    suspend fun deleteWeightLog(id: Int) {
        weightLogDao.deleteWeightLog(id)
    }
}
