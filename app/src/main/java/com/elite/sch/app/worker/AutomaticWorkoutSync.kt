package com.elite.sch.app.worker

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.elite.sch.app.service.GarminSync
import com.elite.sch.app.service.HammerheadConnect
import com.elite.sch.app.service.WahooConnect
import com.google.firebase.auth.FirebaseAuth
import org.json.JSONObject
import java.util.concurrent.TimeUnit

internal object AutomaticWorkoutSync {
    private const val PREFS = "workout_provider_sync"
    const val WAHOO = "wahoo"
    const val HAMMERHEAD = "hammerhead"
    fun enabled(context: Context, provider: String) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        .getBoolean("$provider.enabled", false)

    fun setEnabled(context: Context, provider: String, enabled: Boolean) {
        require(provider == WAHOO || provider == HAMMERHEAD)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("$provider.enabled", enabled).apply()
        val manager = WorkManager.getInstance(context)
        val anyEnabled = enabled(context, WAHOO) || enabled(context, HAMMERHEAD)
        if (anyEnabled) {
            val request = PeriodicWorkRequestBuilder<AutomaticWorkoutSyncWorker>(15, TimeUnit.MINUTES)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()).build()
            manager.enqueueUniquePeriodicWork("automatic-provider-workout-sync", ExistingPeriodicWorkPolicy.UPDATE, request)
            if (enabled) manager.enqueue(OneTimeWorkRequestBuilder<AutomaticWorkoutSyncWorker>()
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()).build())
        } else manager.cancelUniqueWork("automatic-provider-workout-sync")
    }
}

class AutomaticWorkoutSyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return Result.success()
        val providers = listOf(AutomaticWorkoutSync.WAHOO, AutomaticWorkoutSync.HAMMERHEAD)
            .filter { AutomaticWorkoutSync.enabled(applicationContext, it) }
        if (providers.isEmpty()) return Result.success()
        return try {
            val workouts = GarminSync.automaticPlanned(applicationContext)
            for (provider in providers) for (workout in workouts) {
                if (FirebaseAuth.getInstance().currentUser?.uid != uid) return Result.success()
                if (provider == AutomaticWorkoutSync.WAHOO) WahooConnect.call("SendWorkout", workout.payload, uid)
                else HammerheadConnect.call("SendWorkout", workout.payload, uid)
            }
            Result.success()
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            Result.retry()
        }
    }
}
