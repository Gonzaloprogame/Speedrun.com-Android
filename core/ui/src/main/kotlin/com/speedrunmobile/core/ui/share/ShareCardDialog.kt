package com.speedrunmobile.core.ui.share

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.FileProvider
import com.speedrunmobile.core.designsystem.component.GradientButton
import com.speedrunmobile.core.ui.R
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Preview of a [ShareCard] with a "Share" button that opens the system share sheet. */
@Composable
fun ShareCardDialog(card: ShareCard, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val bitmap by produceState<Bitmap?>(null, card) { value = withContext(Dispatchers.Default) { ShareCardRenderer.render(context, card) } }
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.share_title), style = MaterialTheme.typography.titleLarge)
                Box(Modifier.fillMaxWidth().aspectRatio(ShareCardRenderer.WIDTH / ShareCardRenderer.HEIGHT.toFloat()).clip(MaterialTheme.shapes.large), contentAlignment = Alignment.Center) {
                    val b = bitmap
                    if (b == null) CircularProgressIndicator()
                    else Image(b.asImageBitmap(), contentDescription = stringResource(R.string.share_preview), modifier = Modifier.fillMaxWidth())
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onDismiss) { Text(stringResource(R.string.ui_cancel)) }
                    GradientButton(
                        stringResource(R.string.share_action), onClick = { bitmap?.let { shareImage(context, it) }; onDismiss() },
                        modifier = Modifier.weight(1f), icon = Icons.Rounded.Share, enabled = bitmap != null, height = 48.dp,
                    )
                }
            }
        }
    }
}

/** Writes the image to the app cache and opens the share sheet through the app's FileProvider. */
fun shareImage(context: Context, bitmap: Bitmap) {
    val dir = File(context.cacheDir, "shared").apply { mkdirs() }
    dir.listFiles()?.forEach { it.delete() } // keep only the latest card
    val file = File(dir, "speedrun-mobile-${System.currentTimeMillis()}.png")
    file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.share", file)
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        clipData = ClipData.newRawUri(null, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(send, context.getString(R.string.share_action)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}
