package com.elite.sch.app.ui.share

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.core.content.FileProvider
import com.elite.sch.app.ui.components.ShareCardData
import com.elite.sch.app.ui.components.WorkoutFormatters
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * ARQUIVO NOVO. NÃO COMPILADO pelo designer.
 * Ações do menu de compartilhar. Reaproveita o FileProvider JÁ declarado no AndroidManifest
 * (authority "${applicationId}.fileprovider", cache-path "share/" em res/xml/file_paths.xml).
 * Salvar na galeria continua sendo ShareCardGenerator.saveShareCard (existente), chamado pela tela.
 */
object ShareActions {

    private const val IG_PACKAGE = "com.instagram.android"
    private const val WA_PACKAGE = "com.whatsapp"
    private const val WA_BUSINESS_PACKAGE = "com.whatsapp.w4b"
    private const val DAY_MS = 24L * 60 * 60 * 1000

    /** Texto igual ao que o app já usa hoje (WorkoutSummaryScreen.startSharing). */
    fun shareText(data: ShareCardData): String {
        val dist = WorkoutFormatters.formatDistance(data.distanceMeters)
        val time = WorkoutFormatters.formatTime(data.elapsedSeconds)
        val pace = WorkoutFormatters.formatPace(data.distanceMeters, data.elapsedSeconds)
        return "Completei ${data.title} no Elite: $dist em $time • Ritmo $pace"
    }

    /** Grava o PNG em cache/share/ (apaga arquivos com mais de 24 h) e devolve a Uri do FileProvider. */
    fun writeToCache(context: Context, bitmap: Bitmap): Uri {
        check(!bitmap.isRecycled) { "Bitmap já reciclado." }
        val dir = File(context.cacheDir, "share")
        if (!dir.isDirectory) {
            dir.delete() // se existir um ARQUIVO com esse nome, remove para poder criar a pasta
            check(dir.mkdirs() || dir.isDirectory) { "Não foi possível criar a pasta de cache do compartilhamento." }
        }
        val now = System.currentTimeMillis()
        dir.listFiles()?.filter { now - it.lastModified() > DAY_MS }?.forEach { it.delete() }
        val file = File(dir, "elite_${UUID.randomUUID()}.png")
        FileOutputStream(file).use { out ->
            if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) error("Não foi possível gerar o PNG.")
        }
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    fun copyImage(context: Context, uri: Uri) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newUri(context.contentResolver, "Elite", uri))
    }

    fun copyLink(context: Context) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("Elite", ShareConfig.SHARE_URL))
    }

    private fun sendIntent(uri: Uri, text: String): Intent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_TEXT, text)
        clipData = ClipData.newRawUri("Elite", uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    /** Menu padrão do Android (mesmo comportamento de hoje). */
    fun shareMore(context: Context, uri: Uri, text: String) {
        val chooser = Intent.createChooser(sendIntent(uri, text), "Compartilhar no Elite")
        chooser.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }

    /** @return true se abriu o WhatsApp; false se não há WhatsApp instalado (a tela cai no menu padrão). */
    fun shareWhatsApp(context: Context, uri: Uri, text: String): Boolean {
        for (pkg in listOf(WA_PACKAGE, WA_BUSINESS_PACKAGE)) {
            val intent = sendIntent(uri, text).apply { setPackage(pkg); addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            if (intent.resolveActivity(context.packageManager) != null) {
                context.startActivity(intent)
                return true
            }
        }
        return false
    }

    /**
     * Adesivo direto nos Stories do Instagram (o usuário posiciona sobre a foto).
     * Exige ShareConfig.INSTAGRAM_APP_ID preenchido e o <queries> do Instagram no manifest.
     * @return true se abriu o Instagram; false para a tela cair no menu padrão.
     */
    fun shareStories(context: Context, uri: Uri): Boolean {
        if (ShareConfig.INSTAGRAM_APP_ID.isBlank()) return false
        val intent = Intent("com.instagram.share.ADD_TO_STORY").apply {
            setPackage(IG_PACKAGE)
            type = "image/png"
            putExtra("source_application", ShareConfig.INSTAGRAM_APP_ID)
            putExtra("interactive_asset_uri", uri)
            putExtra("top_background_color", "#0A0B09")
            putExtra("bottom_background_color", "#0A0B09")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (intent.resolveActivity(context.packageManager) == null) return false
        context.grantUriPermission(IG_PACKAGE, uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        context.startActivity(intent)
        return true
    }
}
