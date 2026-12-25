package com.sirelon.sellsnap.features.seller.ad.publish_success

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.testTag
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.compose.LocalPlatformContext
import coil3.compose.asPainter
import coil3.request.ErrorResult
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.size.Scale
import com.sirelon.sellsnap.analytics.Analytics
import com.sirelon.sellsnap.analytics.AnalyticsEvents
import com.sirelon.sellsnap.analytics.reportShownError
import com.sirelon.sellsnap.designsystem.AppDimens
import com.sirelon.sellsnap.designsystem.AppTheme
import com.sirelon.sellsnap.designsystem.buttons.AppButton
import com.sirelon.sellsnap.designsystem.buttons.AppButtonDefaults
import com.sirelon.sellsnap.generated.resources.Res
import com.sirelon.sellsnap.generated.resources.generic_error_retry
import com.sirelon.sellsnap.generated.resources.ic_share_2
import com.sirelon.sellsnap.generated.resources.publish_success_share_story
import com.sirelon.sellsnap.platform.ImageSharer
import com.sirelon.sellsnap.platform.rememberImageSharer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

/** One tap's card: its photo, and the signal that the card has been recorded. */
private class StoryCardShare(val photo: Painter) {
    val drawn = CompletableDeferred<Unit>()
}

/** Draws the listing's [StoryCard] and opens the share sheet with it. Nothing without a photo or a sheet. */
@Composable
internal fun ShareStoryButton(
    data: PublishSuccessData,
    modifier: Modifier = Modifier,
    sharer: ImageSharer? = rememberImageSharer(),
    analytics: Analytics = koinInject(),
) {
    val photoUrl = data.primaryImageUrl
    if (sharer == null || photoUrl == null) return

    val context = LocalPlatformContext.current
    val scope = rememberCoroutineScope()
    val layer = rememberGraphicsLayer()
    var share by remember { mutableStateOf<StoryCardShare?>(null) }
    var isSharing by remember { mutableStateOf(false) }
    var isFailed by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxWidth()) {
        Column(
            verticalArrangement = Arrangement.spacedBy(AppDimens.Spacing.m),
        ) {
            AppButton(
                modifier = Modifier.fillMaxWidth().testTag("publish_success_share_story"),
                text = stringResource(Res.string.publish_success_share_story),
                style = AppButtonDefaults.outline(),
                leadingIcon = painterResource(Res.drawable.ic_share_2),
                enabled = !isSharing,
                onClick = {
                    isSharing = true
                    isFailed = false
                    scope.launch {
                        try {
                            val current = StoryCardShare(photo = loadPhoto(context = context, url = photoUrl))
                            share = current
                            current.drawn.await()
                            sharer.share(image = layer.toImageBitmap(), link = data.url)
                            analytics.logEvent(AnalyticsEvents.STORY_CARD_SHARE_OPENED)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            isFailed = true
                            analytics.reportShownError(
                                screen = "publish_success",
                                reason = "share_story_failed",
                                throwable = e,
                            )
                        } finally {
                            share = null
                            isSharing = false
                        }
                    }
                },
            )
            if (isFailed) {
                Text(
                    text = stringResource(Res.string.generic_error_retry),
                    style = AppTheme.typography.body,
                    color = AppTheme.colors.error,
                )
            }
        }
        share?.let { current ->
            StoryCardRecorder(
                title = data.title,
                priceFormatted = data.priceFormatted,
                photo = current.photo,
                layer = layer,
                onDrawn = { current.drawn.complete(Unit) },
            )
        }
    }
}

private suspend fun loadPhoto(context: PlatformContext, url: String): Painter {
    val request = ImageRequest.Builder(context)
        .data(url)
        // Fills the card's square: a landscape photo fitted into it would come out too small to crop.
        .size(width = StoryCardSize.width, height = StoryCardSize.width)
        .scale(Scale.FILL)
        .build()
    return when (val result = SingletonImageLoader.get(context).execute(request)) {
        is SuccessResult -> result.image.asPainter(context)
        is ErrorResult -> throw result.throwable
    }
}
