package com.elite.sch.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.elite.sch.app.ui.theme.EliteTheme

class HealthPrivacyActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { EliteTheme {
            Surface(Modifier.fillMaxSize()) {
                Column(Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    Text("Seus dados no Health Connect", style = MaterialTheme.typography.headlineSmall)
                    Text("Com sua autorização, o ELITE salva sessões de corrida e distância no Health Connect. A sessão registra o início e o fim da corrida e é enviada quando você conclui e salva o treino.")
                    Text("Se você permitir, o ELITE também lê a frequência cardíaca que o seu relógio gravou no Health Connect durante o período de cada corrida. Usamos isso só para mostrar média, mínima, máxima e zonas no resumo do treino. A leitura acontece no aparelho.")
                    Text("Treinos anteriores só são enviados após sua confirmação em Saúde e sensores. Para registros antigos sem horário inicial, usamos a duração e a data disponíveis para estimar o início.")
                    Text("Os batimentos da pulseira são usados ao vivo no aparelho e pelo Coach. Não são enviados ao ranking, ao Firebase ou ao GitHub. Esta versão não envia batimentos ou trajetos ao Health Connect.")
                    Text("Você pode desativar Salvar treinos, revogar permissões e excluir registros nas configurações do Health Connect. Revogar permissões ou apagar os dados locais não apaga registros já enviados. Não usamos esses dados para publicidade ou venda.")
                    Button(onClick = {
                        runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://elitesch.web.app/privacidade.html#health-connect"))) }
                            .onFailure { android.widget.Toast.makeText(this@HealthPrivacyActivity, "Nenhum navegador disponível. As informações principais estão nesta tela.", android.widget.Toast.LENGTH_LONG).show() }
                    }) { Text("Ler política completa") }
                    TextButton(onClick = { finish() }) { Text("Voltar") }
                }
            }
        } }
    }
}
