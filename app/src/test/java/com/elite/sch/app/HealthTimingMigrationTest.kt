package com.elite.sch.app

import android.content.Context
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.test.core.app.ApplicationProvider
import com.elite.sch.app.data.local.BaseMigrations
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class HealthTimingMigrationTest {
    @Test fun migrationPreservesOldRowsAndLeavesUnknownTimesNull() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val helper = FrameworkSQLiteOpenHelperFactory().create(SupportSQLiteOpenHelper.Configuration.builder(context).callback(object : SupportSQLiteOpenHelper.Callback(1) {
            override fun onCreate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE workout_log (id INTEGER PRIMARY KEY, duracaoSegundos INTEGER NOT NULL)")
                db.execSQL("INSERT INTO workout_log VALUES (7, 600)")
                db.execSQL("CREATE TABLE active_run (workoutId INTEGER PRIMARY KEY)")
                db.execSQL("INSERT INTO active_run VALUES (9)")
            }
            override fun onUpgrade(db: androidx.sqlite.db.SupportSQLiteDatabase, old: Int, new: Int) = Unit
        }).build())
        helper.use {
            val db = it.writableDatabase
            BaseMigrations.MIGRATION_14_15.migrate(db)
            db.query("SELECT id, duracaoSegundos, sessionStartMillis, sessionEndMillis FROM workout_log").use { cursor ->
                assertTrue(cursor.moveToFirst()); assertEquals(7, cursor.getInt(0)); assertEquals(600, cursor.getInt(1))
                assertTrue(cursor.isNull(2)); assertTrue(cursor.isNull(3))
            }
            db.query("SELECT workoutId, sessionStartMillis FROM active_run").use { cursor ->
                assertTrue(cursor.moveToFirst()); assertEquals(9, cursor.getInt(0)); assertTrue(cursor.isNull(1))
            }
        }
    }
}
