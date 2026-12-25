package com.sirelon.sellsnap.features.seller.ad.publish_success

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.Density
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import coil3.decode.DataSource
import coil3.intercept.Interceptor
import coil3.request.SuccessResult
import com.sirelon.sellsnap.analytics.Analytics
import com.sirelon.sellsnap.analytics.AnalyticsEvents
import com.sirelon.sellsnap.designsystem.AppTheme
import com.sirelon.sellsnap.platform.ImageSharer
import com.sirelon.sellsnap.storerender.demoImage
import com.sirelon.sellsnap.storerender.demoPhoto
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** Taps the real button and checks the picture the share sheet gets; the photo comes from the test resources. */
@OptIn(DelicateCoilApi::class)
class ShareStoryButtonTest {

    private val data = PublishSuccessData(
        url = "https://www.olx.ua/d/uk/obyavlenie/new-balance-990v5-IDa1b2c3.html",
        title = "Кросівки New Balance 990v5, розмір 42, made in USA",
        priceFormatted = "3 200 грн.",
        primaryImageUrl = demoPhoto("sneakers_1"),
        totalElapsedMs = 52_000L,
    )

    @AfterTest
    fun tearDown() = SingletonImageLoader.reset()

    @Test
    fun `a tap shares the whole story card and the listing link`() {
        val analytics = RecordingAnalytics()
        val shared = mutableListOf<Pair<ImageBitmap, String>>()

        tapShare(analytics = analytics, until = { analytics.events.isNotEmpty() }) { image, link ->
            shared += image to link
        }

        val (image, link) = shared.single()
        assertEquals(data.url, link)
        assertEquals(StoryCardSize.width, image.width)
        assertEquals(StoryCardSize.height, image.height)
        // The corners belong to the background, so a cut or unrecorded card leaves them transparent.
        val pixels = image.toPixelMap()
        assertEquals(1f, pixels[0, 0].alpha)
        assertEquals(1f, pixels[image.width - 1, image.height - 1].alpha)
        assertEquals(listOf(AnalyticsEvents.STORY_CARD_SHARE_OPENED), analytics.events)

        // For eyes: composeApp/build/story-card.png.
        val png = assertNotNull(Image.makeFromBitmap(image.asSkiaBitmap()).encodeToData(EncodedImageFormat.PNG))
        File("build/story-card.png").apply { parentFile.mkdirs() }.writeBytes(png.bytes)
    }

    @Test
    fun `a failed share is reported and does not count as shared`() {
        val analytics = RecordingAnalytics()

        tapShare(analytics = analytics, until = { analytics.exceptions.isNotEmpty() }) { _, _ ->
            error("no share sheet")
        }

        assertEquals(listOf(AnalyticsEvents.ERROR_SHOWN), analytics.events)
        assertTrue(analytics.exceptions.single() is IllegalStateException)
    }

    private fun tapShare(analytics: Analytics, until: () -> Boolean, sharer: ImageSharer) = runBlocking {
        SingletonImageLoader.setUnsafe { context ->
            ImageLoader.Builder(context)
                .components {
                    add(
                        Interceptor { chain ->
                            SuccessResult(
                                image = demoImage("sneakers_1")!!,
                                request = chain.request,
                                dataSource = DataSource.MEMORY,
                            )
                        },
                    )
                }
                .build()
        }
        val scene = ImageComposeScene(
            width = 400,
            height = 200,
            density = Density(1f),
            coroutineContext = coroutineContext,
        ) {
            AppTheme(darkTheme = true) {
                ShareStoryButton(data = data, sharer = sharer, analytics = analytics)
            }
        }
        try {
            var time = 0L
            suspend fun frame() {
                scene.render(time)
                time += 16_000_000L
                delay(16)
            }
            frame()
            val button = Offset(x = 200f, y = 32f)
            scene.sendPointerEvent(PointerEventType.Press, button)
            frame()
            scene.sendPointerEvent(PointerEventType.Release, button)
            withTimeout(20_000) { while (!until()) frame() }
        } finally {
            scene.close()
        }
    }
}

private class RecordingAnalytics : Analytics {
    val events = mutableListOf<String>()
    val exceptions = mutableListOf<Throwable>()

    override fun logEvent(name: String, params: Map<String, Any>) {
        events += name
    }

    override fun recordException(throwable: Throwable, message: String?) {
        exceptions += throwable
    }

    override fun setUserId(userId: String?) = Unit
    override fun setUserProperty(name: String, value: String?) = Unit
    override fun log(message: String) = Unit
    override fun setAnalyticsCollectionEnabled(enabled: Boolean) = Unit
    override fun setCrashlyticsCollectionEnabled(enabled: Boolean) = Unit
}
