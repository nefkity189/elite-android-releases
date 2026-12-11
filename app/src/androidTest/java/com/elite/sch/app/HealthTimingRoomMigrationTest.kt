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

class HealthTimingRoomMigrationTest {
    @Test fun allFiveDatabasesValidateMigration14To15() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val databases: List<Class<out RoomDatabase>> = listOf(AppDatabase::class.java, FreeRunDatabase::class.java, Plan2_5kDatabase::class.java, Plan5kDatabase::class.java, Plan10kDatabase::class.java)
        databases.forEachIndexed { index, type ->
            val name = "health-timing-migration-$index.db"
            context.deleteDatabase(name)
            val schema = instrumentation.context.assets.open("${type.canonicalName}/14.json").bufferedReader().use { JSONObject(it.readText()).getJSONObject("database") }
            val helper = FrameworkSQLiteOpenHelperFactory().create(SupportSQLiteOpenHelper.Configuration.builder(context).name(name).callback(object : SupportSQLiteOpenHelper.Callback(14) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    val entities = schema.getJSONArray("entities")
                    for (i in 0 until entities.length()) {
                        val entity = entities.getJSONObject(i)
                        val table = entity.getString("tableName")
                        db.execSQL(entity.getString("createSql").replace("\${TABLE_NAME}", table))
                        val indices = entity.optJSONArray("indices") ?: org.json.JSONArray()
                        for (j in 0 until indices.length()) db.execSQL(indices.getJSONObject(j).getString("createSql").replace("\${TABLE_NAME}", table))
                    }
                    val queries = schema.getJSONArray("setupQueries")
                    for (i in 0 until queries.length()) db.execSQL(queries.getString(i))
                    db.execSQL("INSERT INTO workout_log (id, workoutId, duracaoSegundos, distanciaMetros, esforcoPercebido, finalizadoEm, gpsRecebidas, gpsAceitas, gpsRejPrecisao, gpsRejAnteriores, gpsRejVelocidade, gpsRejDeslocamento, gpsRejInicio, gpsMaiorIntervaloMs) VALUES (7, 1, 600, 1000.0, 5, 2000000, 0, 0, 0, 0, 0, 0, 0, 0)")
                }
                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            }).build())
            try {
                helper.writableDatabase
                helper.close()
                val database = Room.databaseBuilder(context, type, name).addMigrations(BaseMigrations.MIGRATION_14_15, BaseMigrations.MIGRATION_15_16).build()
                try {
                    database.openHelper.writableDatabase.query("SELECT duracaoSegundos, sessionStartMillis, sessionEndMillis FROM workout_log WHERE id = 7").use { cursor ->
                        assertTrue(cursor.moveToFirst())
                        assertEquals(600, cursor.getInt(0))
                        assertTrue(cursor.isNull(1)); assertTrue(cursor.isNull(2))
                    }
                } finally { database.close() }
            } finally { helper.close(); context.deleteDatabase(name) }
        }
    }
}
