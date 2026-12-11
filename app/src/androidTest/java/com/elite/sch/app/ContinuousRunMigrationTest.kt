package com.elite.sch.app

import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.platform.app.InstrumentationRegistry
import com.elite.sch.app.data.local.*
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class ContinuousRunMigrationTest {
    @Test fun everyDatabasePreservesHistoryAndPausedSessionFrom15To16() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val types: List<Class<out RoomDatabase>> = listOf(AppDatabase::class.java, FreeRunDatabase::class.java,
            Plan2_5kDatabase::class.java, Plan5kDatabase::class.java, Plan10kDatabase::class.java, LongDistanceDatabase::class.java)
        types.forEachIndexed { index, type ->
            val name = "continuous-migration-$index.db"
            context.deleteDatabase(name)
            val schema = instrumentation.context.assets.open("${type.canonicalName}/15.json").bufferedReader()
                .use { JSONObject(it.readText()).getJSONObject("database") }
            val helper = FrameworkSQLiteOpenHelperFactory().create(SupportSQLiteOpenHelper.Configuration.builder(context).name(name)
                .callback(object : SupportSQLiteOpenHelper.Callback(15) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        val entities = schema.getJSONArray("entities")
                        for (i in 0 until entities.length()) {
                            val entity = entities.getJSONObject(i)
                            val table = entity.getString("tableName")
                            db.execSQL(entity.getString("createSql").replace("\${TABLE_NAME}", table))
                            val indices = entity.optJSONArray("indices") ?: org.json.JSONArray()
                            for (j in 0 until indices.length()) db.execSQL(indices.getJSONObject(j).getString("createSql").replace("\${TABLE_NAME}", table))
                        }
                        val setup = schema.getJSONArray("setupQueries")
                        for (i in 0 until setup.length()) db.execSQL(setup.getString(i))
                        db.execSQL("INSERT INTO workout_log (id,workoutId,duracaoSegundos,distanciaMetros,esforcoPercebido,finalizadoEm,gpsRecebidas,gpsAceitas,gpsRejPrecisao,gpsRejAnteriores,gpsRejVelocidade,gpsRejDeslocamento,gpsRejInicio,gpsMaiorIntervaloMs) VALUES (7,1,600,1000.0,5,2000000,0,0,0,0,0,0,0,0)")
                        db.execSQL("INSERT INTO active_run (workoutId,startTimeMillis,elapsedRealtimeBase,pausedElapsedMillis,isPaused,totalDistanceMeters,lastUpdatedMillis,modality,competitionTargetMeters) VALUES (1,123,456,10,1,55.0,999,'livre',0)")
                    }
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                }).build())
            try {
                helper.writableDatabase; helper.close()
                val db = Room.databaseBuilder(context, type, name).addMigrations(BaseMigrations.MIGRATION_15_16).build()
                try {
                    db.openHelper.writableDatabase.query("SELECT duracaoSegundos,distanciaMetros,continuousRunMeters FROM workout_log WHERE id=7").use {
                        assertTrue(it.moveToFirst()); assertEquals(600, it.getInt(0)); assertEquals(1000.0, it.getDouble(1), 0.0); assertTrue(it.isNull(2))
                    }
                    db.openHelper.writableDatabase.query("SELECT isPaused,totalDistanceMeters,continuousRunMeters FROM active_run WHERE workoutId=1").use {
                        assertTrue(it.moveToFirst()); assertEquals(1, it.getInt(0)); assertEquals(55.0, it.getDouble(1), 0.0); assertTrue(it.isNull(2))
                    }
                } finally { db.close() }
            } finally { helper.close(); context.deleteDatabase(name) }
        }
    }
}
