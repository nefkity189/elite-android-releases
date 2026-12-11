package com.elite.sch.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import com.elite.sch.app.data.local.entities.ActiveRunEntity
import com.elite.sch.app.data.local.entities.AutoAdjustmentEntity
import com.elite.sch.app.data.local.entities.CheckinEntity
import com.elite.sch.app.data.local.entities.PlanAdjustmentEntity
import com.elite.sch.app.data.local.entities.PlanEntity
import com.elite.sch.app.data.local.entities.RoutePointEntity
import com.elite.sch.app.data.local.entities.RunnerProfileEntity
import com.elite.sch.app.data.local.entities.WorkoutEntity
import com.elite.sch.app.data.local.entities.WorkoutLogEntity

/**
 * Mesmo schema, arquivos independentes para os modos longos.
 */
@Database(
    entities = [
        RunnerProfileEntity::class,
        PlanEntity::class,
        WorkoutEntity::class,
        RoutePointEntity::class,
        WorkoutLogEntity::class,
        ActiveRunEntity::class,
        PlanAdjustmentEntity::class,
        CheckinEntity::class,
        AutoAdjustmentEntity::class
    ],
    version = 16,
    exportSchema = true
)
abstract class LongDistanceDatabase : BaseAppDatabase() {
    companion object {
        private val instances = mutableMapOf<String,LongDistanceDatabase>()
        @Synchronized fun getInstance(context: Context, modality: String): LongDistanceDatabase {
            require(modality in DatabaseProvider.longModalities)
            return instances.getOrPut(modality) {
                Room.databaseBuilder(context.applicationContext, LongDistanceDatabase::class.java,
                    DatabaseProvider.getDatabaseFileName(modality)).addMigrations(*BaseMigrations.all()).build()
            }
        }
    }
}
