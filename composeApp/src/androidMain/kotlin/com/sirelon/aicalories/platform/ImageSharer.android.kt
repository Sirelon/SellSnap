package com.sirelon.sellsnap.platform

import android.app.Activity
import android.content.ClipData
import android.content.ComponentName
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

private const val JPEG_QUALITY = 92

@Composable
actual fun rememberImageSharer(): ImageSharer? {
    val activity = LocalActivity.current ?: return null
    return remember(activity) { AndroidImageSharer(activity) }
}

private class AndroidImageSharer(private val activity: Activity) : ImageSharer {

    override suspend fun share(image: ImageBitmap, link: String) {
        val uri = withContext(Dispatchers.IO) { save(image.asAndroidBitmap()) }
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "image/jpeg"
            putExtra(Intent.EXTRA_STREAM, uri)
            if (link.isNotBlank()) putExtra(Intent.EXTRA_TEXT, link)
            // The share sheet reads its thumbnail from the clip data.
            clipData = ClipData.newRawUri(null, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(send, null)
            // SellSnap receives shared photos itself (MainActivity), so it would offer itself here.
            .putExtra(Intent.EXTRA_EXCLUDE_COMPONENTS, arrayOf<ComponentName>(activity.componentName))
        activity.startActivity(chooser)
    }

    /** A new name each time, because the receiving app may cache the picture by its uri. */
    private fun save(bitmap: Bitmap): Uri {
        val dir = File(activity.cacheDir, "shared")
        dir.deleteRecursively()
        dir.mkdirs()
        val file = File(dir, "sellsnap_${UUID.randomUUID()}.jpg")
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, it) }
        return FileProvider.getUriForFile(activity, "${activity.packageName}.fileprovider", file)
    }
}
