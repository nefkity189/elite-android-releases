package com.elite.sch.app.ui.components

import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.elite.sch.app.data.cloud.CloudPlanSync

/** Location authorization is separate from automatic plan synchronization. */
@Composable
fun CloudRouteConsent() {
    val authorized by CloudPlanSync.routesEnabled.collectAsStateWithLifecycle()
    val features by com.elite.sch.app.weather.UpgradeFeatures.state.collectAsStateWithLifecycle()
    val modeStatus by com.elite.sch.app.progression.ModeCloudSync.status.collectAsStateWithLifecycle()
    if (features.longModes && modeStatus?.uid == CloudPlanSync.uid()) modeStatus?.let {
        Text(it.message, style = androidx.compose.material3.MaterialTheme.typography.bodySmall)
    }
    if (CloudPlanSync.uid() != null) {
        Text(if (authorized) "Trajetos GPS na nuvem: autorizados nesta conta."
            else "Trajetos GPS na nuvem: não autorizados. Ao abrir um treino, você poderá escolher se deseja salvá-los na nuvem.",
            style = androidx.compose.material3.MaterialTheme.typography.bodySmall)
    }
}

@Composable
internal fun CloudRouteConsentDialog(onAuthorize: () -> Unit, onLocalOnly: () -> Unit, onDismiss: () -> Unit) {
    androidx.compose.material3.AlertDialog(onDismissRequest = onDismiss,
        title = { Text("Salvar seus trajetos na nuvem?") },
        text = { Text("Autorize salvar na sua conta os trajetos GPS dos treinos de 2,5K, 5K, 10K, meia maratona, maratona e ultra, com localização precisa, horários e altitude. A sincronização acontece quando há conexão; corrida livre não está incluída.\n\nVocê pode treinar sem autorizar: o trajeto ficará apenas no aparelho. Depois de autorizar, não perguntaremos novamente nesta conta, salvo após apagar os dados. Rotas antigas precisam existir no aparelho ou em backup local.", modifier = Modifier.verticalScroll(rememberScrollState())) },
        confirmButton = { TextButton(onClick = onAuthorize) { Text("Autorizar e continuar") } },
        dismissButton = { TextButton(onClick = onLocalOnly) { Text("Apenas no aparelho") } })
}
