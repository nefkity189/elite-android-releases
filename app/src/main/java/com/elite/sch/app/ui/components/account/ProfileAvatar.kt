package com.elite.sch.app.ui.components.account

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.elite.sch.app.ui.theme.Olive
import com.elite.sch.app.ui.theme.OliveDark
import com.elite.sch.app.ui.theme.OliveSoft
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream

/**
 * Avatar do perfil. [photo] pode ser o caminho de um arquivo (String), uma Uri recém-escolhida ou null.
 * Sem foto, mostra as iniciais.
 */
@Composable
fun ProfileAvatar(
    initials: String,
    photo: Any?,
    size: Dp,
    corner: Dp,
    modifier: Modifier = Modifier,
    borderWidth: Dp = 2.dp,
    initialsSize: TextUnit = 20.sp
) {
    val context = LocalContext.current
    val bitmap by produceState<ImageBitmap?>(initialValue = null, photo) {
        value = if (photo == null) null else withContext(Dispatchers.IO) {
            runCatching { decodePhoto(context, photo, 512) }.getOrNull()
        }
    }
    val shape = RoundedCornerShape(corner)
    Box(
        modifier.size(size).clip(shape).background(OliveSoft).border(borderWidth, OliveDark, shape),
        contentAlignment = Alignment.Center
    ) {
        val image = bitmap
        if (image != null) {
            Image(bitmap = image, contentDescription = "Foto do perfil", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            Text(initials, color = Olive, fontWeight = FontWeight.Bold, fontSize = initialsSize)
        }
    }
}

private fun <T> withPhotoStream(context: Context, source: Any, block: (InputStream) -> T?): T? = when (source) {
    is String -> File(source).takeIf { it.exists() }?.inputStream()?.use(block)
    is Uri -> context.contentResolver.openInputStream(source)?.use(block)
    else -> null
}

private fun decodePhoto(context: Context, source: Any, maxSide: Int): ImageBitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    withPhotoStream(context, source) { BitmapFactory.decodeStream(it, null, bounds) }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    while (bounds.outWidth / (sample * 2) >= maxSide && bounds.outHeight / (sample * 2) >= maxSide) sample *= 2
    return withPhotoStream(context, source) {
        BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
    }?.asImageBitmap()
}
