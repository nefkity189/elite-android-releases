package com.elite.sch.app.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.install.model.UpdateAvailability
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

private const val PLAY_STORE_URL = "https://play.google.com/store/apps/details?id=com.elite.sch.app"

@Composable
fun AppUpdatePrompt() {
    val context = LocalContext.current
    var updateAvailable by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        AppUpdateManagerFactory.create(context).appUpdateInfo
            .addOnSuccessListener { info ->
                updateAvailable = info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE
            }
    }

    if (updateAvailable) {
        AlertDialog(
            onDismissRequest = { updateAvailable = false },
            title = { Text("Atualização disponível") },
            text = {
                androidx.compose.foundation.layout.Column {
                    Text("Uma nova versão do ELITE está disponível na Play Store.")
                    Text(
                        text = "Toque abaixo para abrir a página do ELITE.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    updateAvailable = false
                    openPlayStore(context)
                }) { Text("Abrir Play Store") }
            },
            dismissButton = {
                Button(onClick = {
                    updateAvailable = false
                }) { Text("Agora não") }
            },
        )
    }
}

private fun openPlayStore(context: Context) {
    val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=com.elite.sch.app"))
    runCatching { context.startActivity(marketIntent) }
        .getOrElse {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(PLAY_STORE_URL)))
        }
}
