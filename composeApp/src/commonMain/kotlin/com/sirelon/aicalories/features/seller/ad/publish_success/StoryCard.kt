package com.sirelon.sellsnap.features.seller.ad.publish_success

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sirelon.sellsnap.designsystem.AppDimens
import com.sirelon.sellsnap.designsystem.AppTheme
import com.sirelon.sellsnap.generated.resources.Res
import com.sirelon.sellsnap.generated.resources.ic_camera
import com.sirelon.sellsnap.generated.resources.ic_snap_logo
import org.jetbrains.compose.resources.painterResource

/** A 9:16 story in pixels, the size every phone shares it at. */
internal val StoryCardSize = IntSize(width = 1080, height = 1920)

// The card is a picture: the seller's screen density, font scale and dark theme must not change it.
private val StoryCardDensity = Density(density = 3f, fontScale = 1f)

private val StoryCardTop = Color(0xFF14978C)
private val StoryCardBottom = Color(0xFF0B4F4A)

/**
 * The picture a seller posts to their stories: photo, price, title and a small SellSnap mark. It
 * holds no words of our own, so it needs no translation. Inferred: story apps draw their own
 * controls over the top and bottom of the picture, so the card stays in the middle.
 */
@Composable
internal fun StoryCard(
    title: String,
    priceFormatted: String,
    photo: Painter,
    modifier: Modifier = Modifier,
) {
    AppTheme(darkTheme = false) {
        Column(
            modifier = modifier
                .background(Brush.verticalGradient(listOf(StoryCardTop, StoryCardBottom)))
                .padding(horizontal = AppDimens.Spacing.xl8),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(AppDimens.Spacing.xl6, Alignment.CenterVertically),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(AppDimens.BorderRadius.xl11))
                    .background(AppTheme.colors.surfaceLowest)
                    .padding(AppDimens.Spacing.xl),
            ) {
                Image(
                    painter = photo,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(AppDimens.BorderRadius.xl6)),
                )
                Column(
                    modifier = Modifier.padding(
                        start = AppDimens.Spacing.m,
                        end = AppDimens.Spacing.m,
                        top = AppDimens.Spacing.xl3,
                        bottom = AppDimens.Spacing.m,
                    ),
                    verticalArrangement = Arrangement.spacedBy(AppDimens.Spacing.xs),
                ) {
                    Text(
                        text = priceFormatted,
                        style = AppTheme.typography.headline.copy(fontSize = 34.sp, lineHeight = 40.sp),
                        color = AppTheme.colors.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = title,
                        style = AppTheme.typography.subTitle,
                        color = AppTheme.colors.onSurface,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(AppDimens.Spacing.s),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = painterResource(Res.drawable.ic_snap_logo),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(AppDimens.Size.xl5),
                )
                Text(
                    text = "SellSnap",
                    style = AppTheme.typography.subTitle,
                    color = Color.White,
                )
            }
        }
    }
}

/**
 * Lays [StoryCard] out at [StoryCardSize] and records it into [layer] instead of the screen, taking
 * no space. [onDrawn] runs after each recording; [layer] holds the picture from then on.
 */
@Composable
internal fun StoryCardRecorder(
    title: String,
    priceFormatted: String,
    photo: Painter,
    layer: GraphicsLayer,
    onDrawn: () -> Unit,
) {
    CompositionLocalProvider(LocalDensity provides StoryCardDensity) {
        StoryCard(
            title = title,
            priceFormatted = priceFormatted,
            photo = photo,
            modifier = Modifier
                .layout { measurable, _ ->
                    val card = measurable.measure(
                        Constraints.fixed(width = StoryCardSize.width, height = StoryCardSize.height),
                    )
                    layout(width = 0, height = 0) { card.place(x = 0, y = 0) }
                }
                .drawWithContent {
                    layer.record(size = StoryCardSize) { this@drawWithContent.drawContent() }
                    onDrawn()
                },
        )
    }
}

@Preview(widthDp = 360, heightDp = 640)
@Composable
private fun StoryCardPreview() {
    StoryCard(
        title = "Кросівки Nike Air Max 90, розмір 42",
        priceFormatted = "1 850 грн.",
        photo = painterResource(Res.drawable.ic_camera),
        modifier = Modifier.size(width = 360.dp, height = 640.dp),
    )
}
