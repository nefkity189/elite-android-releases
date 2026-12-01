package com.elite.sch.app.tracker

import com.elite.sch.app.data.competition.OnlineMissionResult

object RaceCommentary {
    fun milestone(uid: String, localMeters: Int, targetMeters: Int, players: List<OnlineMissionResult>, nowMs: Long): String? {
        val finished = players.count { it.finishedAt != null && it.withdrawnAt == null }
        val active = players.filter { it.startedAt != null && it.finishedAt == null && it.withdrawnAt == null }
            .sortedWith(compareByDescending<OnlineMissionResult> { if (it.uid == uid) localMeters else (it.progressKm*1000).toInt() }.thenBy { it.uid })
        val index = active.indexOfFirst { it.uid == uid }
        if (index < 0) return null
        val rank = finished+index+1
        val position = if (rank == 1) "Você lidera pelos últimos dados!" else "Pelos últimos dados, você está em ${ordinal(rank)} lugar."
        val opponent = if (index == 0) active.getOrNull(1) else active.first()
        val update = opponent?.updatedAt?.toDate()?.time ?: opponent?.startedAt?.toDate()?.time
        val gap = when {
            opponent == null -> "Você é o último atleta ainda correndo. Siga até o fim!"
            update == null || nowMs-update !in 0L..30_000L -> "Os adversários estão sem atualização recente. Posição provisória, mantenha o ritmo!"
            index == 0 -> "O ${ordinal(rank+1)} colocado vem a cerca de ${(localMeters-opponent.progressKm*1000).toInt().coerceAtLeast(0)} metros atrás de você. Segure essa vantagem!"
            else -> "O ${ordinal(finished+1)} colocado está a cerca de ${(opponent.progressKm*1000-localMeters).toInt().coerceAtLeast(0)} metros à frente. Vamos buscar!"
        }
        return "${localMeters/500*500} metros percorridos! $position $gap Faltam ${(targetMeters-localMeters).coerceAtLeast(0)} metros para a chegada."
    }
    private fun ordinal(rank: Int): String = listOf("primeiro", "segundo", "terceiro", "quarto", "quinto", "sexto", "sétimo", "oitavo", "nono", "décimo")
        .getOrNull(rank-1) ?: "${rank}º"
}
