package com.elite.sch.app.data.local

import android.content.Context

/**
 * Fábrica de bancos de dados por modalidade.
 * Cada modalidade (livre, plano_2_5k, plano_5k, plano_10k) possui seu próprio banco de dados.
 * Instâncias são cacheadas por modalidade.
 */
object DatabaseProvider {

    fun getDatabase(modality: String, context: Context): BaseAppDatabase {
        return when (modality) {
            MODALIDADE_LIVRE -> FreeRunDatabase.getInstance(context)
            MODALIDADE_2_5K -> Plan2_5kDatabase.getInstance(context)
            MODALIDADE_5K -> AppDatabase.getInstance(context)
            MODALIDADE_10K -> Plan10kDatabase.getInstance(context)
            MODALIDADE_21K, MODALIDADE_42K, MODALIDADE_50K -> LongDistanceDatabase.getInstance(context, modality)
            else -> throw IllegalArgumentException("Modalidade desconhecida: $modality")
        }
    }

    const val MODALIDADE_LIVRE = "livre"
    const val MODALIDADE_2_5K = "plano_2_5k"
    const val MODALIDADE_5K = "plano_5k"
    const val MODALIDADE_10K = "plano_10k"

    const val MODALIDADE_21K = "plano_21k"
    const val MODALIDADE_42K = "plano_42k"
    const val MODALIDADE_50K = "plano_50k"
    val longModalities = listOf(MODALIDADE_21K, MODALIDADE_42K, MODALIDADE_50K)
    val paidModalities = listOf(MODALIDADE_2_5K, MODALIDADE_5K, MODALIDADE_10K) + longModalities
    val allModalities = listOf(MODALIDADE_LIVRE) + paidModalities
    fun title(modality: String): String = when(modality) {
        MODALIDADE_LIVRE -> "Corrida livre"
        MODALIDADE_2_5K -> "2,5 km"
        MODALIDADE_5K -> "5 km"
        MODALIDADE_10K -> "10 km"
        MODALIDADE_21K -> "Meia maratona"
        MODALIDADE_42K -> "Maratona"
        MODALIDADE_50K -> "Ultra 50 km"
        else -> modality
    }

    fun getDatabaseFileName(modality: String): String {
        return when (modality) {
            MODALIDADE_LIVRE -> "primeiro_5k_livre.db"
            MODALIDADE_2_5K -> "primeiro_5k_2_5k.db"
            MODALIDADE_5K -> "primeiro_5k.db"
            MODALIDADE_10K -> "primeiro_5k_10k.db"
            MODALIDADE_21K, MODALIDADE_42K, MODALIDADE_50K -> "elite_$modality.db"
            else -> throw IllegalArgumentException("Modalidade desconhecida: $modality")
        }
    }
}