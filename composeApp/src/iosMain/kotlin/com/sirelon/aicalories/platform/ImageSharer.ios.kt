package com.sirelon.sellsnap.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.uikit.LocalUIViewController
import com.sirelon.sellsnap.features.media.toNSData
import kotlinx.cinterop.useContents
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import platform.CoreGraphics.CGRectMake
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIImage
import platform.UIKit.UIViewController
import platform.UIKit.popoverPresentationController

private const val JPEG_QUALITY = 92

@Composable
actual fun rememberImageSharer(): ImageSharer? {
    val controller = LocalUIViewController.current
    return remember(controller) { IosImageSharer(controller) }
}

private class IosImageSharer(private val controller: UIViewController) : ImageSharer {

    /**
     * Shares the picture alone. Inferred: an app that takes one picture, such as Instagram, drops
     * out of the sheet when a link comes with it. The link has its own Copy pill on the screen.
     */
    override suspend fun share(image: ImageBitmap, link: String) {
        val uiImage = withContext(Dispatchers.Default) {
            val jpeg = Image.makeFromBitmap(image.asSkiaBitmap())
                .encodeToData(EncodedImageFormat.JPEG, JPEG_QUALITY)
            jpeg?.let { UIImage.imageWithData(it.bytes.toNSData()) }
        }
        checkNotNull(uiImage) { "The story card could not be encoded" }

        val sheet = UIActivityViewController(activityItems = listOf(uiImage), applicationActivities = null)
        // On iPad the sheet is a popover, and UIKit throws when a popover has no anchor.
        sheet.popoverPresentationController?.let { popover ->
            popover.sourceView = controller.view
            popover.sourceRect = controller.view.bounds.useContents {
                CGRectMake(size.width / 2, size.height / 2, 0.0, 0.0)
            }
            popover.permittedArrowDirections = 0u
        }
        controller.presentViewController(sheet, animated = true, completion = null)
    }
}
