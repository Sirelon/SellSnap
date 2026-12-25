package com.sirelon.sellsnap.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap

/** Hands a picture to the system share sheet. */
fun interface ImageSharer {
    /** [link] goes along as text where the platform can carry both. Returns once the sheet is open. */
    suspend fun share(image: ImageBitmap, link: String)
}

/** Null where the platform has no share sheet (desktop, web): show no share button there. */
@Composable
expect fun rememberImageSharer(): ImageSharer?
