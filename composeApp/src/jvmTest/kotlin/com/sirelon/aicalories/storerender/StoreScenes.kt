package com.sirelon.sellsnap.storerender

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.mohamedrejeb.calf.io.KmpFile
import com.sirelon.sellsnap.SellerRootTab
import com.sirelon.sellsnap.features.media.upload.UploadedFile
import com.sirelon.sellsnap.features.media.upload.UploadingItem
import com.sirelon.sellsnap.features.seller.ad.generate_ad.AiProcessingScreen
import com.sirelon.sellsnap.features.seller.ad.generate_ad.GenerateAdContract
import com.sirelon.sellsnap.features.seller.ad.generate_ad.GenerateAdScreenContent
import java.io.File
import kotlin.test.Test

/** A real file holding demo photo [name], for screens that take picked files. */
fun demoFile(name: String): KmpFile {
    val file = File(System.getProperty("java.io.tmpdir"), "store-demo/$name.jpg")
    if (!file.exists()) {
        file.parentFile.mkdirs()
        file.writeBytes(StoreRenderer::class.java.getResourceAsStream("/store-demo/$name.jpg")!!.readBytes())
    }
    return KmpFile(file)
}

/**
 * Shrink that keeps the floating "Create with AI" button off the photos and Camera / Gallery.
 * Check the frame after changing a value: at some densities the photo grid rounds one pixel too
 * wide and drops from three columns to two.
 */
private fun StoreDevice.newListingUiScale(): Float = when (this) {
    // Grows, not shrinks: hides the strip of the hint card that showed above the button.
    StoreDevice.ANDROID_PHONE -> 1.01f
    StoreDevice.ANDROID_TABLET -> 0.90f
    else -> 1f
}

/** Shrink that fits the icon badge and the tip on short windows, also where Kazakh wraps to more lines. */
private fun StoreDevice.aiWritingUiScale(): Float = when (this) {
    StoreDevice.ANDROID_PHONE -> 0.88f
    StoreDevice.ANDROID_TABLET -> 0.85f
    else -> 1f
}

/** Draws [content] at [scale] of its real size, for content a still frame cannot scroll to. */
@Composable
internal fun ScaledUi(scale: Float, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(density.density * scale, density.fontScale),
        // The home-bar strip belongs to the device frame, so it keeps its pixel height.
        LocalStoreBottomInset provides LocalStoreBottomInset.current / scale,
        content = content,
    )
}

/**
 * Every scene the store screenshots are cut from. Order here is not the store order: the
 * manifest `store/tools/scenes.json` picks scenes and binds each one to its caption.
 *
 * Run: `STORE_RENDER=1 ./gradlew :composeApp:jvmTest --tests '*StoreScenesTest*'`, narrowed with
 * `STORE_RENDER_SCENES`, `STORE_RENDER_DEVICES`, `STORE_RENDER_LANGS`, `STORE_RENDER_THEMES`
 * (comma-separated). Without `STORE_RENDER=1` the test does nothing, so CI stays fast.
 */
val storeScenes: List<StoreScene> = listOf(
    StoreScene(id = "new_listing", fullBleedBottom = true) { ctx ->
        ScaledUi(ctx.device.newListingUiScale()) { AppChrome(tab = SellerRootTab.GenerateAd) { GenerateAdScreenContent(
            state = GenerateAdContract.GenerateAdState(
                prompt = ctx.demo.hint,
                uploads = listOf("sneakers_1", "sneakers_2", "sneakers_3").associate { name ->
                    demoFile(name) to UploadingItem(
                        progress = 1.0,
                        uploadedFile = UploadedFile(id = name, path = demoPhoto(name)),
                    )
                },
            ),
            hintSpeechToText = null,
            snackbarHostState = remember { SnackbarHostState() },
            onPromptChanged = {},
            onTakePhotoClick = {},
            onUploadClick = {},
            onRemovePhoto = {},
            onSubmitClick = {},
            onOpenDraft = {},
            onSeeAllDrafts = {},
            onReconnect = {},
        ) } }
    },
    StoreScene(id = "ai_writing") { ctx ->
        ScaledUi(ctx.device.aiWritingUiScale()) {
            AiProcessingScreen(
                completedSteps = 3,
                isGuestMode = false,
                onCancelClick = {},
            )
        }
    },
) + previewScenes + sellerScenes

class StoreScenesTest {
    @Test
    fun render() {
        if (System.getenv("STORE_RENDER") != "1") return
        StoreRenderer.renderAll(storeScenes)
    }
}
