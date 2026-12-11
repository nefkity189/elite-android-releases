package com.elite.sch.app.ui.components.account

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.elite.sch.app.account.UserAccount
import com.elite.sch.app.ui.components.EliteDialog
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

@Composable
internal fun AccountDeletionDialog(account: UserAccount, onDismiss: () -> Unit,
    onDelete: suspend (String) -> Unit, onAccepted: () -> Unit) {
    var confirmed by remember(account.uid) { mutableStateOf(false) }
    var busy by remember(account.uid) { mutableStateOf(false) }
    var error by remember(account.uid) { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    EliteDialog(title = "Excluir sua conta definitivamente?", destructive = true,
        onDismiss = { if (!busy) onDismiss() }, dismissLabel = if (busy) null else "Agora não",
        text = "A conta ${account.email} e seus dados na nuvem serão excluídos pelo servidor. Os dados e backups internos deste aplicativo também serão apagados neste aparelho e corridas em andamento serão interrompidas. Esta ação é irreversível. Após a conclusão, você poderá criar uma nova conta com o mesmo e-mail, começando do zero.",
        confirmLabel = if (busy) "Enviando pedido…" else "Excluir definitivamente",
        confirmTestTag = "acct.delete.confirm", confirmEnabled = confirmed && !busy,
        onConfirm = {
            if (confirmed && !busy) {
                busy = true; error = null
                scope.launch {
                    try {
                        withTimeout(30_000) { onDelete(account.uid) }
                        onAccepted()
                    } catch (_: TimeoutCancellationException) {
                        error = "Ainda não foi possível confirmar o pedido. O servidor pode tê-lo recebido; tente novamente para verificar. Um pedido já aceito continua mesmo se você fechar esta tela."
                    } catch (cancelled: CancellationException) { throw cancelled }
                    catch (failure: Exception) {
                        error = if (failure is FirebaseFirestoreException && failure.code == FirebaseFirestoreException.Code.PERMISSION_DENIED)
                            "O servidor não autorizou a exclusão desta conta. Tente novamente. Se continuar, procure suporte."
                        else "Não foi possível confirmar o pedido. Verifique a conexão e tente novamente. Um pedido já aceito continua no servidor."
                    } finally { busy = false }
                }
            }
        }, content = {
            Text("Backups exportados ou compartilhados e registros no Health Connect precisam ser apagados separadamente. Uma prova em andamento pode manter só identificador técnico, UF e largada até a limpeza diária após três horas; o comprovante técnico do pedido fica por 30 dias mais o intervalo diário.", style = MaterialTheme.typography.bodySmall)
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                .toggleable(value = confirmed, enabled = !busy, role = Role.Checkbox, onValueChange = { confirmed = it })
                .testTag("acct.delete.ack")) {
                Checkbox(checked = confirmed, onCheckedChange = null, enabled = !busy)
                Text("Entendi que a exclusão é irreversível e quero excluir esta conta e seus dados.", style = MaterialTheme.typography.bodySmall)
            }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.testTag("acct.delete.error")) }
        })
}
