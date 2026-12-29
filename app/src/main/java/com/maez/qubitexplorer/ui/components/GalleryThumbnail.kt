package com.maez.qubitexplorer.ui.components

import android.os.Environment
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maez.qubitexplorer.R
import com.maez.qubitexplorer.model.GalleryMedia
import com.maez.qubitexplorer.model.formatDuration
import com.maez.qubitexplorer.services.GalleryThumbnails
import com.maez.qubitexplorer.ui.theme.BgElevated

/** Nombre de una carpeta para mostrar: la raíz del almacenamiento interno se llama "0" en disco. */
@Composable
fun folderLabel(path: String): String =
    if (path == Environment.getExternalStorageDirectory().absolutePath) stringResource(R.string.explorer_interno)
    else path.substringAfterLast('/')

/** Foto o video a sangre; los videos llevan su duración en la esquina. */
@Composable
fun GalleryThumbnail(media: GalleryMedia, sizePx: Int, modifier: Modifier = Modifier, showDuration: Boolean = true) {
    val context = LocalContext.current
    var bitmap by remember(media, sizePx) { mutableStateOf(GalleryThumbnails.cached(media, sizePx)) }
    LaunchedEffect(media, sizePx) {
        if (bitmap == null) bitmap = GalleryThumbnails.load(context, media, sizePx)
    }
    Box(modifier.background(BgElevated)) {
        bitmap?.let {
            Image(it, contentDescription = media.file.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
        if (media.isVideo && showDuration) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(4.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.Black.copy(alpha = 0.6f))
                    .padding(start = 2.dp, end = 5.dp, top = 1.dp, bottom = 1.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                if (media.durationMs > 0L) {
                    Text(formatDuration(media.durationMs), color = Color.White, fontSize = 10.sp, lineHeight = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
