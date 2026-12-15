package com.elite.sch.app.ui.share.video

/**
 * Tudo que o vídeo mostra, já pronto (formatado pelos WorkoutFormatters existentes).
 */
data class ShareVideoSplit(val paceSeconds: Int)      // ritmo do km completo (KmSplit já calculado por KmSplitsCalculator)

data class ShareVideoData(
    val athleteName: String,                    // "Atleta ELITE" se o perfil não tiver nome
    val athleteInitial: String,                 // inicial para o marcador quando não há foto
    val athletePhoto: android.graphics.Bitmap?, // foto de perfil, se existir
    val route: ShareVideoRoute,
    val totalMeters: Int,
    val elapsedSeconds: Int,
    val splits: List<ShareVideoSplit>,          // um por km completo; 1..MAX_KM
    /** Frequência cardíaca média e amostras por fração de distância. null = esconder tudo que é FC. */
    val avgHeartRate: Int?,
    val heartRateAt: ((fraction: Float) -> Int?)?,
    val url: String = ShareVideoConfig.URL,
)

object ShareVideoConfig {
    /** Texto do chip do canto superior esquerdo. Troque pelo @ oficial do ELITE. */
    const val URL = "elitesch.web.app"
    /** O vídeo mostra no máximo 12 chips de km; acima disso, agrupe de 2 em 2 km (decisão do dono). */
    const val MAX_KM_CHIPS = 12
    /** Corridas com menos de 1 km: sem chips, sem barras, sem bolhas (o resto funciona igual). */
    const val MIN_METERS = 300
    const val BITRATE = 6_000_000
    const val I_FRAME_INTERVAL_S = 1
}
