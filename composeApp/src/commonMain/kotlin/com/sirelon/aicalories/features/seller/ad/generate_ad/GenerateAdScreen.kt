package com.sirelon.sellsnap.features.seller.ad.generate_ad

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.mohamedrejeb.calf.io.KmpFile
import com.mohamedrejeb.calf.permissions.Camera
import com.mohamedrejeb.calf.permissions.Permission
import com.mohamedrejeb.calf.picker.FilePickerSelectionMode
import com.sirelon.sellsnap.designsystem.AppCard
import com.sirelon.sellsnap.designsystem.AppDimens
import com.sirelon.sellsnap.designsystem.AppTheme
import com.sirelon.sellsnap.designsystem.centeredContentWidth
import com.sirelon.sellsnap.designsystem.centeredListPadding
import com.sirelon.sellsnap.designsystem.centeredTwoPaneWidth
import com.sirelon.sellsnap.designsystem.IconWithBackground
import com.sirelon.sellsnap.designsystem.Input
import com.sirelon.sellsnap.designsystem.isExpandedWidthWindow
import com.sirelon.sellsnap.designsystem.isShortWindow
import com.sirelon.sellsnap.designsystem.ObserveAsEvents
import com.sirelon.sellsnap.designsystem.buttons.AppButton
import com.sirelon.sellsnap.designsystem.buttons.AppButtonDefaults
import com.sirelon.sellsnap.designsystem.dismissKeyboardOnTapOutside
import com.sirelon.sellsnap.designsystem.performStepFeedback
import com.sirelon.sellsnap.designsystem.rememberKeyboardDismissAction
import com.sirelon.sellsnap.features.media.PermissionDialogs
import com.sirelon.sellsnap.features.media.rememberPermissionController
import com.sirelon.sellsnap.features.media.rememberPhotoPickerController
import com.sirelon.sellsnap.features.media.ui.CameraGalleryPicker
import com.sirelon.sellsnap.features.media.ui.MAX_PHOTOS
import com.sirelon.sellsnap.features.media.ui.PhotosGrid
import com.sirelon.sellsnap.features.seller.ad.AdvertisementWithAttributes
import com.sirelon.sellsnap.features.seller.drafts.Draft
import com.sirelon.sellsnap.features.seller.drafts.ui.DraftsSection
import com.sirelon.sellsnap.generated.resources.Res
import com.sirelon.sellsnap.generated.resources.action_reconnect_target_account
import com.sirelon.sellsnap.generated.resources.generate_ad_reconnect_hint
import com.sirelon.sellsnap.generated.resources.add_photos_to_continue
import com.sirelon.sellsnap.features.media.DictatePill
import com.sirelon.sellsnap.features.media.ListeningStrip
import com.sirelon.sellsnap.features.media.SpeechToText
import com.sirelon.sellsnap.features.media.rememberSpeechToText
import com.sirelon.sellsnap.generated.resources.ai_hint_label
import com.sirelon.sellsnap.generated.resources.ai_hint_placeholder
import com.sirelon.sellsnap.generated.resources.generate_ad_guest_connect_hint
import com.sirelon.sellsnap.generated.resources.generate_with_ai
import com.sirelon.sellsnap.generated.resources.ic_check
import com.sirelon.sellsnap.generated.resources.ic_snap_logo
import com.sirelon.sellsnap.generated.resources.ic_sparkles
import com.sirelon.sellsnap.generated.resources.new_listing
import com.sirelon.sellsnap.generated.resources.new_listing_subtitle
import com.sirelon.sellsnap.generated.resources.sellsnap_title
import com.sirelon.sellsnap.generated.resources.snap_photo_ad_desc
import com.sirelon.sellsnap.generated.resources.tip_angles
import com.sirelon.sellsnap.generated.resources.tip_defects
import com.sirelon.sellsnap.generated.resources.tip_lighting
import com.sirelon.sellsnap.generated.resources.tips_for_better_photos
import com.sirelon.sellsnap.generated.resources.turn_stuff_into_olx_listings
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel


@Composable
fun GenerateAdScreen(
    openAdPreview: (AdvertisementWithAttributes) -> Unit,
    openDrafts: () -> Unit,
    openReconnect: () -> Unit,
    modifier: Modifier = Modifier,
    onLoadingChanged: (Boolean) -> Unit = {},
) {
    val viewModel: GenerateAdViewModel = koinViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val permissionController = rememberPermissionController(permission = Permission.Camera)
    val navigationEventState = rememberNavigationEventState(currentInfo = NavigationEventInfo.None)

    DisposableEffect(state.isLoading) {
        onLoadingChanged(state.isLoading)
        onDispose { onLoadingChanged(false) }
    }

    NavigationBackHandler(
        state = navigationEventState,
        isBackEnabled = state.isLoading,
        onBackCompleted = { viewModel.onEvent(GenerateAdContract.GenerateAdEvent.Cancel) },
    )

    val photoPicker = rememberPhotoPickerController(
        permissionController = permissionController,
        // Remaining slots, not a flat MAX_PHOTOS: Android/iOS enforce this in the native picker UI
        // itself, so a seller who already has photos sees the real number they can still add,
        // rather than picking a full batch of MAX_PHOTOS and having some silently dropped.
        // coerceAtLeast(2): Android's PickMultipleVisualMedia contract throws on construction -
        // not just on launch - for maxItems <= 1 (require(maxItems > 1)), and this value is built
        // on every recomposition regardless of whether the add button is even visible, so 0 or 1
        // remaining slots (7-8 existing photos) would otherwise crash the screen. The floor of 2
        // means a seller with 7 photos can still over-pick by one; onFileResult's running-total cap
        // (see its KDoc) is what actually enforces MAX_PHOTOS, this is only the UX nicety on top.
        // Photos that skip this picker entirely (OS share sheet, screenshot-mode seeding - see
        // GenerateAdViewModel.observeSharedImages/seedScreenshotPhotos) rely on that cap alone.
        selectionMode = FilePickerSelectionMode.Multiple(
            maxItems = (MAX_PHOTOS - state.uploads.size).coerceIn(2, MAX_PHOTOS),
        ),
        onResult = { selectionResult ->
            viewModel.onEvent(GenerateAdContract.GenerateAdEvent.UploadFilesResult(result = selectionResult))
        },
    )

    ObserveAsEvents(viewModel.effects) { effect ->
        when (effect) {
            is GenerateAdContract.GenerateAdEffect.ShowMessage -> {
                snackbarHostState.showSnackbar(effect.message)
            }

            is GenerateAdContract.GenerateAdEffect.OpenAdPreview -> openAdPreview(effect.ad)

            GenerateAdContract.GenerateAdEffect.OpenDrafts -> openDrafts()

            GenerateAdContract.GenerateAdEffect.OpenReconnect -> openReconnect()
        }
    }

    val hapticFeedback = LocalHapticFeedback.current

    AnimatedContent(state.isLoading) {
        if (it) {
            AiProcessingScreen(
                completedSteps = state.completedSteps,
                isGuestMode = state.isGuestMode,
                onCancelClick = { viewModel.onEvent(GenerateAdContract.GenerateAdEvent.Cancel) },
                modifier = modifier,
            )
        } else {
            // In this branch so listening stops when generation starts and the hint is locked.
            val hintSpeechToText = rememberSpeechToText(
                languageTag = null,
                onResult = { viewModel.onEvent(GenerateAdContract.GenerateAdEvent.PromptDictated(it)) },
                onError = { viewModel.onEvent(GenerateAdContract.GenerateAdEvent.DictationFailed(it)) },
            )
            GenerateAdScreenContent(
                state = state,
                hintSpeechToText = hintSpeechToText,
                snackbarHostState = snackbarHostState,
                onPromptChanged = {
                    viewModel.onEvent(GenerateAdContract.GenerateAdEvent.PromptChanged(it))
                },
                onTakePhotoClick = { photoPicker.captureWithCamera() },
                onUploadClick = { photoPicker.pickFromGallery() },
                onRemovePhoto = { file ->
                    viewModel.onEvent(GenerateAdContract.GenerateAdEvent.RemovePhoto(file))
                },
                onSubmitClick = {
                    hapticFeedback.performStepFeedback()
                    viewModel.onEvent(GenerateAdContract.GenerateAdEvent.Submit)
                },
                onOpenDraft = {
                    viewModel.onEvent(GenerateAdContract.GenerateAdEvent.OpenDraft(it))
                },
                onSeeAllDrafts = {
                    viewModel.onEvent(GenerateAdContract.GenerateAdEvent.OpenAllDrafts)
                },
                onReconnect = {
                    viewModel.onEvent(GenerateAdContract.GenerateAdEvent.ReconnectClicked)
                },
                modifier = modifier,
            )
        }
    }

    PermissionDialogs(
        controller = permissionController,
    )
}

@Composable
internal fun GenerateAdScreenContent(
    state: GenerateAdContract.GenerateAdState,
    hintSpeechToText: SpeechToText?,
    snackbarHostState: SnackbarHostState,
    onPromptChanged: (String) -> Unit,
    onTakePhotoClick: () -> Unit,
    onUploadClick: () -> Unit,
    onRemovePhoto: (KmpFile) -> Unit,
    onSubmitClick: () -> Unit,
    onOpenDraft: (Draft) -> Unit,
    onSeeAllDrafts: () -> Unit,
    onReconnect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dismissKeyboard = rememberKeyboardDismissAction()

    // Landscape tablets and desktop: photos on the left, draft, tips and prompt on the right,
    // the CTA under the right pane. Narrower windows keep the one centred column.
    val isTwoPane = isExpandedWidthWindow()
    // Short windows tighten the gaps and never show the welcome card; one-column windows drop the
    // card once a photo is added. Both keep the photos, "Add" and Camera / Gallery above the CTA.
    val isShort = isShortWindow()
    val showHeader = !isShort && (isTwoPane || state.uploads.isEmpty())
    val itemSpacing = if (isShort) AppDimens.Spacing.xl3 else AppDimens.Spacing.xl6
    val ctaBar: @Composable (Modifier, PaddingValues) -> Unit = { barModifier, barPadding ->
        Box(
            modifier = barModifier
                .imePadding()
                .navigationBarsPadding()
                .padding(barPadding),
        ) {
            MagicCtaBar(
                hasPhotos = state.uploads.isNotEmpty(),
                canSubmit = state.canSubmit,
                onSubmitClick = onSubmitClick,
                onAddPhotoClick = onTakePhotoClick,
            )
        }
    }
    val photoItems: LazyListScope.() -> Unit = {
        photoItems(
            state = state,
            showHeader = showHeader,
            onTakePhotoClick = onTakePhotoClick,
            onUploadClick = onUploadClick,
            onRemovePhoto = onRemovePhoto,
            onReconnect = onReconnect,
        )
    }
    val promptItems: LazyListScope.() -> Unit = {
        promptItems(
            state = state,
            hintSpeechToText = hintSpeechToText,
            onPromptChanged = onPromptChanged,
            onOpenDraft = onOpenDraft,
            onSeeAllDrafts = onSeeAllDrafts,
        )
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .dismissKeyboardOnTapOutside(dismissKeyboard),
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            // Opaque, so the list scrolling behind the bar does not show around the button.
            if (!isTwoPane) {
                ctaBar(
                    Modifier.background(AppTheme.colors.background).centeredContentWidth(),
                    PaddingValues(
                        start = AppDimens.Spacing.xl3,
                        top = AppDimens.Spacing.m,
                        end = AppDimens.Spacing.xl3,
                        bottom = AppDimens.Spacing.xl3,
                    ),
                )
            }
        }
    ) { padding ->
        if (isTwoPane) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("generate_ad_screen")
                    .padding(padding)
                    .consumeWindowInsets(padding)
                    .centeredTwoPaneWidth()
                    .padding(horizontal = AppDimens.Spacing.xl3),
                horizontalArrangement = Arrangement.spacedBy(AppDimens.Spacing.xl6),
            ) {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    contentPadding = PaddingValues(vertical = AppDimens.Spacing.xl3),
                    verticalArrangement = Arrangement.spacedBy(itemSpacing),
                    content = photoItems,
                )
                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = AppDimens.Spacing.xl3),
                        verticalArrangement = Arrangement.spacedBy(itemSpacing),
                        content = promptItems,
                    )
                    // The scaffold's padding already lifts the pane above the keyboard and the
                    // navigation bar, so the bar's own inset padding adds nothing here.
                    ctaBar(Modifier.fillMaxWidth(), PaddingValues(vertical = AppDimens.Spacing.xl3))
                }
            }
        } else {
            BoxWithConstraints(modifier = Modifier.fillMaxSize().consumeWindowInsets(padding)) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("generate_ad_screen"),
                    contentPadding = centeredListPadding(base = padding, padding = AppDimens.Spacing.xl3),
                    verticalArrangement = Arrangement.spacedBy(itemSpacing)
                ) {
                    photoItems()
                    promptItems()
                }
            }
        }
    }
}

private fun LazyListScope.photoItems(
    state: GenerateAdContract.GenerateAdState,
    showHeader: Boolean,
    onTakePhotoClick: () -> Unit,
    onUploadClick: () -> Unit,
    onRemovePhoto: (KmpFile) -> Unit,
    onReconnect: () -> Unit,
) {
    // Keys hold the scroll position when the header leaves the list.
    if (showHeader) {
        item(key = "header") {
            SellerHeader()
        }
    }
    item(key = "title") {
        PageTitle()
    }

    if (state.showGuestConnectHint) {
        item {
            GuestConnectHintCard()
        }
    }

    state.reconnectAccountName?.let { accountName ->
        item {
            ReconnectCard(accountName = accountName, onReconnect = onReconnect)
        }
    }

    state.errorMessage?.let { errorMessage ->
        item {
            ErrorMessageCard(message = errorMessage)
        }
    }

    item(key = "photos") {
        PhotosGrid(
            files = state.uploads,
            onAddPhoto = onTakePhotoClick,
            onRemovePhoto = onRemovePhoto,
            interactionEnabled = !state.isLoading,
        )
    }
    if (state.uploads.size < MAX_PHOTOS) {
        item(key = "photo_sources") {
            Box {
                CameraGalleryPicker(
                    onCameraClick = onTakePhotoClick,
                    onGalleryClick = onUploadClick,
                    enabled = !state.isLoading,
                )
            }
        }
    }
}

private fun LazyListScope.promptItems(
    state: GenerateAdContract.GenerateAdState,
    hintSpeechToText: SpeechToText?,
    onPromptChanged: (String) -> Unit,
    onOpenDraft: (Draft) -> Unit,
    onSeeAllDrafts: () -> Unit,
) {
    if (state.latestDraft != null) {
        item {
            DraftsSection(
                latestDraft = state.latestDraft,
                currency = state.draftsCurrency,
                onOpen = onOpenDraft,
                onSeeAll = onSeeAllDrafts,
            )
        }
    }

    item(key = "tips") {
        TipsSection()
    }
    item(key = "prompt") {
        PromptSection(
            value = state.prompt,
            enabled = !state.isLoading,
            speechToText = hintSpeechToText,
            onValueChange = onPromptChanged,
            modifier = Modifier.testTag("generate_ad_prompt"),
        )
    }
}

@Composable
private fun GuestConnectHintCard(modifier: Modifier = Modifier) {
    AppCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = AppTheme.colors.primary.copy(alpha = 0.12f),
        contentColor = AppTheme.colors.primary,
    ) {
        Text(
            text = stringResource(Res.string.generate_ad_guest_connect_hint),
            modifier = Modifier.padding(AppDimens.Spacing.xl3),
            style = AppTheme.typography.body,
            color = AppTheme.colors.primary,
        )
    }
}

@Composable
private fun ReconnectCard(
    accountName: String,
    onReconnect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AppCard(
        modifier = modifier.fillMaxWidth().testTag("generate_ad_reconnect_card"),
        containerColor = AppTheme.colors.primary.copy(alpha = 0.12f),
        contentColor = AppTheme.colors.primary,
    ) {
        Column(
            modifier = Modifier.padding(AppDimens.Spacing.xl3),
            verticalArrangement = Arrangement.spacedBy(AppDimens.Spacing.xl3),
        ) {
            Text(
                text = stringResource(Res.string.generate_ad_reconnect_hint),
                style = AppTheme.typography.body,
                color = AppTheme.colors.primary,
            )
            AppButton(
                text = stringResource(Res.string.action_reconnect_target_account, accountName),
                onClick = onReconnect,
                modifier = Modifier.fillMaxWidth(),
                style = AppButtonDefaults.primary(),
            )
        }
    }
}

@Composable
private fun ErrorMessageCard(
    message: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(AppDimens.BorderRadius.xl3),
        color = AppTheme.colors.error.copy(alpha = 0.12f),
    ) {
        Text(
            text = message,
            modifier = Modifier.padding(AppDimens.Spacing.xl3),
            style = AppTheme.typography.body,
            fontWeight = FontWeight.Medium,
            color = AppTheme.colors.error,
        )
    }
}

@Composable
private fun MagicCtaBar(
    hasPhotos: Boolean,
    canSubmit: Boolean,
    onSubmitClick: () -> Unit,
    onAddPhotoClick: () -> Unit,
) {
    AppButton(
        modifier = Modifier.fillMaxWidth().testTag("generate_ad_submit_button"),
        style = AppButtonDefaults.primary(),
        text = if (hasPhotos)
            stringResource(Res.string.generate_with_ai)
        else
            stringResource(Res.string.add_photos_to_continue),
        onClick = {
            if (hasPhotos) {
                if (canSubmit) onSubmitClick()
            } else {
                onAddPhotoClick()
            }
        },
        leadingIcon = if (hasPhotos) painterResource(Res.drawable.ic_sparkles) else null,
    )
}

@Composable
private fun SellerHeader(
    modifier: Modifier = Modifier
) {
    val primaryBrush = rememberPrimaryBrush()
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(AppDimens.BorderRadius.xl11))
            .background(primaryBrush)
            .padding(AppDimens.Spacing.xl6)
    ) {
        Box(
            modifier = Modifier
                .size(AppDimens.Size.xl21 + AppDimens.Size.xl)
                .align(Alignment.TopEnd)
                .offset(
                    x = AppDimens.Spacing.xl10,
                    y = -(AppDimens.Size.xl8 + AppDimens.Size.xl4),
                )
                .background(AppTheme.colors.onPrimary.copy(alpha = 0.1f), CircleShape)
        )
        Box(
            modifier = Modifier
                .size(AppDimens.Size.xl14 + AppDimens.Size.xl9)
                .align(Alignment.BottomStart)
                .offset(
                    x = -(AppDimens.Spacing.xl5 + AppDimens.Spacing.l),
                    y = AppDimens.Spacing.xl5 + AppDimens.Spacing.l,
                )
                .background(AppTheme.colors.onPrimary.copy(alpha = 0.1f), CircleShape)
        )

        Column(
            verticalArrangement = Arrangement.spacedBy(AppDimens.Spacing.xl5)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppDimens.Spacing.xl)
            ) {
                IconWithBackground(
                    modifier = Modifier.size(AppDimens.Size.xl11),
                    backgroundColor = AppTheme.colors.onPrimary,
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_snap_logo),
                        contentDescription = null,
                        tint = AppTheme.colors.primary,
                    )
                }
                Text(
                    text = stringResource(Res.string.sellsnap_title),
                    color = AppTheme.colors.onPrimary,
                    fontSize = AppDimens.TextSize.xl6,
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                text = stringResource(Res.string.turn_stuff_into_olx_listings),
                color = AppTheme.colors.onPrimary,
                fontSize = AppDimens.TextSize.xl6,
                fontWeight = FontWeight.ExtraBold,
                lineHeight = AppDimens.TextSize.xl8
            )

            Text(
                text = stringResource(Res.string.snap_photo_ad_desc),
                color = AppTheme.colors.onPrimary.copy(alpha = 0.9f),
                fontSize = AppDimens.TextSize.xl3,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun PageTitle(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(AppDimens.Spacing.m),
    ) {
        Text(
            text = stringResource(Res.string.new_listing),
            fontSize = AppDimens.TextSize.xl7,
            fontWeight = FontWeight.ExtraBold,
            color = AppTheme.colors.onSurface,
        )
        Text(
            text = stringResource(Res.string.new_listing_subtitle),
            fontSize = AppDimens.TextSize.xl3,
            fontWeight = FontWeight.Normal,
            color = AppTheme.colors.onSurfaceMuted,
        )
    }
}

@Composable
private fun InfoSection(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(AppDimens.BorderRadius.xl7),
        color = AppTheme.colors.surfaceHigh,
        shadowElevation = AppDimens.Size.xxs,
    ) {
        content()
    }
}

@Composable
private fun PromptSection(
    value: String,
    enabled: Boolean,
    speechToText: SpeechToText?,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    InfoSection(modifier = modifier) {
        Column(
            modifier = Modifier.padding(AppDimens.Spacing.xl6),
            verticalArrangement = Arrangement.spacedBy(AppDimens.Spacing.xl3),
        ) {
            Text(
                text = stringResource(Res.string.ai_hint_label),
                fontSize = AppDimens.TextSize.xl5,
                fontWeight = FontWeight.Bold,
                color = AppTheme.colors.onSurface,
            )
            Input(
                value = value,
                onValueChange = { onValueChange(it.take(MAX_PROMPT_CHARS)) },
                enabled = enabled,
                modifier = Modifier.fillMaxWidth(),
                placeholder = stringResource(Res.string.ai_hint_placeholder),
                maxCharacters = MAX_PROMPT_CHARS,
            )
            if (speechToText != null && enabled) {
                ListeningStrip(speechToText = speechToText)
                DictatePill(
                    speechToText = speechToText,
                    modifier = Modifier.testTag("generate_ad_dictate_pill"),
                )
            }
        }
    }
}

@Composable
private fun TipsSection(
    modifier: Modifier = Modifier
) {
    InfoSection(modifier = modifier) {
        Column(
            modifier = Modifier.padding(AppDimens.Spacing.xl5),
            verticalArrangement = Arrangement.spacedBy(AppDimens.Spacing.l)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(AppDimens.Spacing.xl3)
            ) {
                IconWithBackground(
                    modifier = Modifier.size(AppDimens.Size.xl11),
                    backgroundColor = AppTheme.colors.surface,
                ) {
                    Icon(
                        imageVector = Icons.Default.FlashOn,
                        contentDescription = null,
                        tint = AppTheme.colors.primary
                    )
                }

                Text(
                    text = stringResource(Res.string.tips_for_better_photos),
                    fontSize = AppDimens.TextSize.xl4,
                    fontWeight = FontWeight.Bold,
                    color = AppTheme.colors.onSurface
                )
            }

            TipItem(text = stringResource(Res.string.tip_lighting))
            TipItem(text = stringResource(Res.string.tip_angles))
            TipItem(text = stringResource(Res.string.tip_defects))
        }
    }
}

@Composable
private fun TipItem(
    text: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppDimens.Spacing.m)
    ) {
        Icon(
            painter = painterResource(Res.drawable.ic_check),
            contentDescription = null,
            modifier = Modifier.size(AppDimens.Size.xl4),
            tint = AppTheme.colors.success
        )
        Text(
            text = text,
            fontSize = AppDimens.TextSize.xl2,
            color = AppTheme.colors.onSurfaceMuted,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun rememberPrimaryBrush(): Brush {
    val primaryBright = AppTheme.colors.primaryBright
    val primary = AppTheme.colors.primary
    return remember(primaryBright, primary) {
        Brush.linearGradient(listOf(primaryBright, primary))
    }
}

@PreviewLightDark
@Composable
private fun GenerateAdScreenEmptyPreview() {
    AppTheme {
        GenerateAdScreenContent(
            state = GenerateAdContract.GenerateAdState(),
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
        )
    }
}

@PreviewLightDark
@Composable
private fun GenerateAdScreenWithPromptPreview() {
    AppTheme {
        GenerateAdScreenContent(
            state = GenerateAdContract.GenerateAdState(
                prompt = "Nike Air Max 90, size 42, worn 2 months",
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
        )
    }
}
