package com.elite.sch.app.ui.screens

import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Mail
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.elite.sch.app.account.AccountDialog
import com.elite.sch.app.account.UserAccount
import com.elite.sch.app.ui.components.EliteButton
import com.elite.sch.app.ui.components.Hairline
import com.elite.sch.app.ui.components.SectionTitle
import com.elite.sch.app.ui.components.SettingsGroup
import com.elite.sch.app.ui.components.SubScreenTopBar
import com.elite.sch.app.ui.components.account.AccountDeletionDialog
import com.elite.sch.app.ui.components.account.AccountDialogs
import com.elite.sch.app.ui.components.account.ProfileAvatar
import com.elite.sch.app.ui.components.account.accountInitials
import com.elite.sch.app.ui.components.eliteTextFieldColors
import com.elite.sch.app.ui.theme.Amber
import com.elite.sch.app.ui.theme.Background
import com.elite.sch.app.ui.theme.EliteSpacing
import com.elite.sch.app.ui.theme.Field
import com.elite.sch.app.ui.theme.LineStrong
import com.elite.sch.app.ui.theme.OnOlive
import com.elite.sch.app.ui.theme.Olive
import com.elite.sch.app.ui.theme.OliveSoft
import com.elite.sch.app.ui.theme.RedText
import com.elite.sch.app.ui.theme.Text as TextColor
import com.elite.sch.app.ui.theme.TextMuted
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/**
 * Dados da conta: foto, nome, e-mail (só leitura), nascimento e estado numa tela só.
 * Salvar grava nome, nascimento e foto de uma vez. O estado continua sendo gravado pela folha de estados,
 * e Sair/Excluir seguem exatamente os mesmos fluxos de antes.
 */
@Composable
fun AccountDataScreen(
    account: UserAccount,
    userName: String,
    photoPath: String?,
    birthDate: String?,
    dialog: AccountDialog,
    onBack: () -> Unit,
    onSave: suspend (name: String, birthDate: String?, newPhoto: Uri?) -> Unit,
    onPickUf: () -> Unit,
    onRequestSignOut: () -> Unit,
    onSignOut: () -> Unit,
    onDismissDialog: () -> Unit,
    onUfConfirm: (String) -> Unit,
    onDeleteAccount: suspend (String) -> Unit,
    modifier: Modifier = Modifier,
    signInMethod: String = "Google"
) {
    val context = LocalContext.current
    val savedBirthDigits = birthDate.orEmpty().filter(Char::isDigit)
    var nameInput by remember(userName) { mutableStateOf(userName) }
    var birthDigits by remember(savedBirthDigits) { mutableStateOf(savedBirthDigits) }
    var pickedPhoto by remember { mutableStateOf<Uri?>(null) }
    var selectedUf by remember { mutableStateOf<String?>(null) }
    var requestDeletion by remember(account.uid) { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(photoPath) { pickedPhoto = null }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) pickedPhoto = uri
    }
    val birthComplete = birthDigits.length == 8
    val birthValid = birthDigits.isEmpty() || isValidBirth(birthDigits)
    val dirty = nameInput.trim() != userName || birthDigits != savedBirthDigits || pickedPhoto != null
    val canSave = dirty && birthValid && nameInput.isNotBlank()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Background)
            .statusBarsPadding()
            .testTag("screen_account_data")
    ) {
        SubScreenTopBar(title = "Dados da conta", onBack = onBack, modifier = Modifier.padding(horizontal = 4.dp), backTestTag = "account_data_back")
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = EliteSpacing.screenHorizontal),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(88.dp)) {
                    ProfileAvatar(
                        initials = accountInitials(account.displayName),
                        photo = pickedPhoto ?: photoPath,
                        size = 88.dp, corner = 28.dp, initialsSize = 32.sp
                    )
                    Box(
                        Modifier.align(Alignment.BottomEnd).offset(8.dp, 8.dp).size(32.dp)
                            .clip(CircleShape).background(Olive).border(3.dp, Background, CircleShape)
                            .clickable { picker.launch("image/*") }.testTag("account_data_photo_camera"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.PhotoCamera, contentDescription = "Trocar foto", tint = OnOlive, modifier = Modifier.size(16.dp))
                    }
                }
                TextButton(onClick = { picker.launch("image/*") }, modifier = Modifier.testTag("account_data_photo")) {
                    Text("Trocar foto", color = Olive, fontWeight = FontWeight.SemiBold)
                }
            }

            FieldLabel("Como devemos te chamar?")
            OutlinedTextField(
                value = nameInput, onValueChange = { nameInput = it }, singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("account_data_name"), colors = eliteTextFieldColors()
            )
            Hint("Aparece na saudação da tela Hoje.")

            Spacer(Modifier.height(8.dp))
            SectionTitle("Entrar no Elite")
            SettingsGroup {
                InfoRow(Icons.Outlined.Mail, "E-mail", account.email)
                Hairline()
                InfoRow(Icons.Outlined.Shield, "Você entra com", signInMethod)
            }

            Spacer(Modifier.height(8.dp))
            SectionTitle("Sobre você")
            FieldLabel("Data de nascimento")
            OutlinedTextField(
                value = birthDigits,
                onValueChange = { birthDigits = it.filter(Char::isDigit).take(8) },
                singleLine = true,
                isError = birthComplete && !birthValid,
                visualTransformation = BirthDateMask,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                placeholder = { Text("dd/mm/aaaa", color = TextMuted) },
                modifier = Modifier.fillMaxWidth().testTag("account_data_birth"),
                colors = eliteTextFieldColors()
            )
            if (birthComplete && !birthValid) Text("Data inválida.", color = RedText, style = MaterialTheme.typography.labelSmall)
            else Hint("Só você vê. Ela conta para as regras de idade do ranking.")

            Spacer(Modifier.height(4.dp))
            FieldLabel("Estado")
            Row(
                Modifier.fillMaxWidth().height(56.dp).clip(RoundedCornerShape(14.dp)).background(Field)
                    .border(1.dp, LineStrong, RoundedCornerShape(14.dp))
                    .clickable { selectedUf = account.uf; onPickUf() }
                    .padding(horizontal = 16.dp).testTag("acct.in.uf"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(account.uf ?: "Escolher", color = if (account.uf == null) Amber else TextColor, modifier = Modifier.weight(1f))
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = TextMuted)
            }
            Hint("Usado no ranking Meu estado.")
            Spacer(Modifier.height(8.dp))
        }

        Column(Modifier.padding(horizontal = EliteSpacing.screenHorizontal).padding(bottom = 16.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                TextButton(onClick = onRequestSignOut, modifier = Modifier.heightIn(min = 48.dp).testTag("acct.in.signout")) {
                    Text("Sair da conta", color = TextMuted)
                }
                TextButton(onClick = { requestDeletion = true }, modifier = Modifier.heightIn(min = 48.dp).testTag("acct.in.delete.request")) {
                    Text("Excluir conta e dados", color = TextMuted)
                }
            }
            EliteButton(
                text = "Salvar",
                onClick = {
                    val birth = birthDigits.takeIf { it.length == 8 }?.let { "${it.substring(0, 2)}/${it.substring(2, 4)}/${it.substring(4)}" }
                    if (!saving) scope.launch {
                        saving = true
                        try {
                            onSave(nameInput.trim(), birth, pickedPhoto)
                            Toast.makeText(context, "Dados salvos", Toast.LENGTH_SHORT).show()
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (error: Exception) {
                            Log.e("AccountDataScreen", "Falha ao salvar dados da conta", error)
                            Toast.makeText(context, "Não foi possível salvar. Verifique a conexão e tente novamente.", Toast.LENGTH_LONG).show()
                        } finally {
                            saving = false
                        }
                    }
                },
                enabled = canSave && !saving,
                modifier = Modifier.fillMaxWidth().height(56.dp).testTag("account_data_save")
            )
        }
    }

    if (requestDeletion) AccountDeletionDialog(
        account = account, onDismiss = { requestDeletion = false },
        onDelete = onDeleteAccount, onAccepted = {
            requestDeletion = false
            Toast.makeText(context, "Pedido aceito. A exclusão continuará automaticamente no servidor. Após a conclusão, você poderá criar outra conta com o mesmo e-mail.", Toast.LENGTH_LONG).show()
        })
    AccountDialogs(dialog = dialog, selectedUf = selectedUf, onDismissDialog = onDismissDialog, onSignOut = onSignOut, onUfConfirm = onUfConfirm)
}

@Composable
private fun FieldLabel(text: String) {
    Text(text, color = TextColor, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
}

@Composable
private fun Hint(text: String) {
    Text(text, color = TextMuted, style = MaterialTheme.typography.labelSmall)
}

@Composable
private fun InfoRow(icon: ImageVector, label: String, value: String) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 66.dp).padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(OliveSoft), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = Olive, modifier = Modifier.size(20.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(label, color = TextMuted, style = MaterialTheme.typography.labelSmall)
            Text(value, color = TextColor, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Valida dd/MM/aaaa: data real, não futura, ano a partir de 1900. */
private fun isValidBirth(digits: String): Boolean {
    if (digits.length != 8) return false
    val format = java.text.SimpleDateFormat("ddMMyyyy", Locale.ROOT).apply { isLenient = false }
    val date = runCatching { format.parse(digits) }.getOrNull() ?: return false
    val year = digits.substring(4).toInt()
    return year >= 1900 && !date.after(java.util.Date())
}

/** Mostra os dígitos como dd/mm/aaaa sem guardar as barras. */
private object BirthDateMask : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val digits = text.text.take(8)
        val shown = buildString {
            digits.forEachIndexed { i, c ->
                if (i == 2 || i == 4) append('/')
                append(c)
            }
        }
        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int =
                minOf(if (offset <= 1) offset else if (offset <= 3) offset + 1 else offset + 2, shown.length)
            override fun transformedToOriginal(offset: Int): Int =
                minOf(if (offset <= 2) offset else if (offset <= 5) offset - 1 else offset - 2, digits.length).coerceAtLeast(0)
        }
        return TransformedText(AnnotatedString(shown), mapping)
    }
}
