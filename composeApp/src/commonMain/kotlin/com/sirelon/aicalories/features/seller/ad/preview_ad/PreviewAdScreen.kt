package com.sirelon.sellsnap.features.seller.ad.preview_ad

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastRoundToInt
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.mohamedrejeb.calf.permissions.CoarseLocation
import com.mohamedrejeb.calf.permissions.Permission
import com.sirelon.sellsnap.analytics.Analytics
import com.sirelon.sellsnap.analytics.AnalyticsEvents
import com.sirelon.sellsnap.designsystem.AppAvatar
import com.sirelon.sellsnap.designsystem.AppDimens
import com.sirelon.sellsnap.designsystem.AppScaffold
import com.sirelon.sellsnap.designsystem.AppTheme
import com.sirelon.sellsnap.designsystem.Cell
import com.sirelon.sellsnap.designsystem.DigitOnlyInputTransformation
import com.sirelon.sellsnap.designsystem.Input
import com.sirelon.sellsnap.designsystem.Pill
import com.sirelon.sellsnap.designsystem.ThousandSeparatorOutputTransformation
import com.sirelon.sellsnap.designsystem.TransparentInput
import com.sirelon.sellsnap.designsystem.buttons.AppButton
import com.sirelon.sellsnap.designsystem.buttons.AppButtonDefaults
import com.sirelon.sellsnap.designsystem.centeredContentWidth
import com.sirelon.sellsnap.designsystem.centeredTwoPaneWidth
import com.sirelon.sellsnap.designsystem.dismissKeyboardOnTapOutside
import com.sirelon.sellsnap.designsystem.dismissKeyboardOnVerticalDrag
import com.sirelon.sellsnap.designsystem.isExpandedWidthWindow
import com.sirelon.sellsnap.designsystem.pager.ImagesCarousel
import com.sirelon.sellsnap.designsystem.performErrorFeedback
import com.sirelon.sellsnap.designsystem.performSuccessFeedback
import com.sirelon.sellsnap.designsystem.rememberKeyboardDismissAction
import com.sirelon.sellsnap.designsystem.shimmer
import com.sirelon.sellsnap.features.media.DictatePill
import com.sirelon.sellsnap.features.media.ListeningStrip
import com.sirelon.sellsnap.features.media.PermissionController
import com.sirelon.sellsnap.features.media.SpeechToTextError
import com.sirelon.sellsnap.features.media.messageRes
import com.sirelon.sellsnap.features.media.rememberPermissionController
import com.sirelon.sellsnap.features.media.rememberSpeechToText
import com.sirelon.sellsnap.features.seller.ad.formatFriendlyElapsedTime
import com.sirelon.sellsnap.features.seller.ad.preview_ad.PreviewAdContract.AttributesLoadState
import com.sirelon.sellsnap.features.seller.ad.preview_ad.PreviewAdContract.PreviewAdEvent
import com.sirelon.sellsnap.features.seller.ad.preview_ad.PreviewAdContract.PreviewAdEvent.CategorySelected
import com.sirelon.sellsnap.features.seller.ad.preview_ad.ui.GuestConnectPromptSheet
import com.sirelon.sellsnap.features.seller.ad.screenshotMode
import com.sirelon.sellsnap.features.seller.categories.domain.OlxCategory
import com.sirelon.sellsnap.features.seller.categories.domain.ValidationError
import com.sirelon.sellsnap.features.seller.categories.ui.AttributeItem
import com.sirelon.sellsnap.features.seller.currency.domain.OlxCurrency
import com.sirelon.sellsnap.features.seller.location.OlxLocation
import com.sirelon.sellsnap.generated.resources.Res
import com.sirelon.sellsnap.generated.resources.account_business_badge
import com.sirelon.sellsnap.generated.resources.ad_category_label
import com.sirelon.sellsnap.generated.resources.ad_description_label
import com.sirelon.sellsnap.generated.resources.ad_location_label
import com.sirelon.sellsnap.generated.resources.ad_price_ai_estimated_range
import com.sirelon.sellsnap.generated.resources.ad_title_label
import com.sirelon.sellsnap.generated.resources.ad_your_price
import com.sirelon.sellsnap.generated.resources.back
import com.sirelon.sellsnap.generated.resources.change_button
import com.sirelon.sellsnap.generated.resources.copy_pill_copied
import com.sirelon.sellsnap.generated.resources.copy_pill_default
import com.sirelon.sellsnap.generated.resources.dictate_pill
import com.sirelon.sellsnap.generated.resources.dictate_pill_listening
import com.sirelon.sellsnap.generated.resources.error_attr_above_maximum
import com.sirelon.sellsnap.generated.resources.error_attr_below_minimum
import com.sirelon.sellsnap.generated.resources.error_attr_invalid_selection
import com.sirelon.sellsnap.generated.resources.error_attr_multiple_values_not_allowed
import com.sirelon.sellsnap.generated.resources.error_attr_must_be_numeric
import com.sirelon.sellsnap.generated.resources.error_attr_required
import com.sirelon.sellsnap.generated.resources.error_attributes_load_failed
import com.sirelon.sellsnap.generated.resources.guest_connect_olx_cta
import com.sirelon.sellsnap.generated.resources.guest_open_olx
import com.sirelon.sellsnap.generated.resources.ic_arrow_left
import com.sirelon.sellsnap.generated.resources.ic_arrow_right
import com.sirelon.sellsnap.generated.resources.ic_check
import com.sirelon.sellsnap.generated.resources.ic_chevron_right
import com.sirelon.sellsnap.generated.resources.ic_circle_alert
import com.sirelon.sellsnap.generated.resources.ic_circle_check_big
import com.sirelon.sellsnap.generated.resources.ic_copy
import com.sirelon.sellsnap.generated.resources.ic_layout_grid
import com.sirelon.sellsnap.generated.resources.ic_mic
import com.sirelon.sellsnap.generated.resources.ic_pen_line
import com.sirelon.sellsnap.generated.resources.ic_refresh_cw
import com.sirelon.sellsnap.generated.resources.ic_share_2
import com.sirelon.sellsnap.generated.resources.ic_sparkles
import com.sirelon.sellsnap.generated.resources.ic_thumbs_down
import com.sirelon.sellsnap.generated.resources.ic_thumbs_up
import com.sirelon.sellsnap.generated.resources.ic_user
import com.sirelon.sellsnap.generated.resources.ic_wand_sparkles
import com.sirelon.sellsnap.generated.resources.improve_sheet_polish
import com.sirelon.sellsnap.generated.resources.improve_sheet_regenerate
import com.sirelon.sellsnap.generated.resources.improve_sheet_title
import com.sirelon.sellsnap.generated.resources.location_detecting
import com.sirelon.sellsnap.generated.resources.location_not_available
import com.sirelon.sellsnap.generated.resources.polish_sheet_placeholder
import com.sirelon.sellsnap.generated.resources.preview_ai_pick_looks_right
import com.sirelon.sellsnap.generated.resources.preview_ai_pick_mark
import com.sirelon.sellsnap.generated.resources.preview_ai_picks_title
import com.sirelon.sellsnap.generated.resources.polish_pill
import com.sirelon.sellsnap.generated.resources.preview_ai_pill
import com.sirelon.sellsnap.generated.resources.preview_copy_description
import com.sirelon.sellsnap.generated.resources.preview_copy_title
import com.sirelon.sellsnap.generated.resources.preview_field_updated
import com.sirelon.sellsnap.generated.resources.preview_fix_pick
import com.sirelon.sellsnap.generated.resources.preview_on_olx_title
import com.sirelon.sellsnap.generated.resources.preview_problems_title
import com.sirelon.sellsnap.generated.resources.preview_ready_in
import com.sirelon.sellsnap.generated.resources.preview_sheet_done
import com.sirelon.sellsnap.generated.resources.publish_errors
import com.sirelon.sellsnap.generated.resources.publish_on_olx
import com.sirelon.sellsnap.generated.resources.publish_target_account_fallback_name
import com.sirelon.sellsnap.generated.resources.publish_target_account_label
import com.sirelon.sellsnap.generated.resources.publish_updating_listing
import com.sirelon.sellsnap.generated.resources.retry
import com.sirelon.sellsnap.generated.resources.validation_error_desc_too_short
import com.sirelon.sellsnap.generated.resources.validation_error_no_category
import com.sirelon.sellsnap.generated.resources.validation_error_no_location
import com.sirelon.sellsnap.generated.resources.validation_error_title_too_short
import com.sirelon.sellsnap.generated.resources.vote_down_label
import com.sirelon.sellsnap.generated.resources.vote_up_label
import com.sirelon.sellsnap.platform.openUrl
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.time.Duration.Companion.milliseconds


@Composable
@OptIn(ExperimentalFoundationApi::class)
internal fun PreviewAdContentRoute(
    viewModel: PreviewAdViewModel,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onChangeCategoryClick: () -> Unit,
    pendingCategory: OlxCategory?,
    onCategoryConsumed: () -> Unit,
    onChangeLocationClick: () -> Unit,
    pendingLocation: OlxLocation?,
    onLocationConsumed: () -> Unit,
    // Analytics source for the add-account events: `preview_cta` or `preview_prompt`.
    onConnectOlxClick: (source: String) -> Unit,
    onPublishConfirmationRequested: () -> Unit,
    onTargetAccountRowClick: () -> Unit,
    showImagesPreview: (List<String>, Int) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val locationPermissionController =
        rememberPermissionController(permission = Permission.CoarseLocation)

    LaunchedEffect(pendingCategory) {
        if (pendingCategory != null) {
            viewModel.onEvent(CategorySelected(pendingCategory))
            onCategoryConsumed()
        }
    }

    LaunchedEffect(pendingLocation) {
        if (pendingLocation != null) {
            viewModel.onEvent(PreviewAdEvent.LocationSelected(pendingLocation))
            onLocationConsumed()
        }
    }

    if (state.isSessionResolved && !state.isGuest) {
        AutoDetectLocation(viewModel::onEvent, locationPermissionController)
    }

    PreviewAdScreenContent(
        state = state,
        titleState = viewModel.titleState,
        descriptionState = viewModel.descriptionState,
        descriptionDictationLanguageTag = viewModel.descriptionDictationLanguageTag,
        onEvent = viewModel::onEvent,
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onChangeLocationClick = onChangeLocationClick,
        onConnectOlxClick = onConnectOlxClick,
        onPublishConfirmationRequested = onPublishConfirmationRequested,
        onTargetAccountRowClick = onTargetAccountRowClick,
        showImagesPreview = showImagesPreview,
    )
}

/**
 * Detects the city on open, without any dialog: a denied permission here stays silent, and the
 * seller sets the city from the Location row instead.
 */
@Composable
private fun AutoDetectLocation(
    onEvent: (PreviewAdEvent) -> Unit,
    locationPermissionController: PermissionController,
) {
    LaunchedEffect(Unit) {
        locationPermissionController.requestPermission(quiet = true) {
            onEvent(PreviewAdEvent.FetchLocation)
        }
    }
}

/** The sheet open over the preview (SIR-219). Title and description are edited in one; the AI pill opens [Improve]. */
private enum class PreviewSheet { Title, Description, Improve }

/**
 * One item of "Before you publish" (SIR-219): a field that stops the publish. [code] is the
 * `types` value of `ad_preview_problems_shown`.
 */
private sealed interface PreviewProblem {
    val code: String

    data object TitleTooShort : PreviewProblem {
        override val code = "title"
    }

    data object DescriptionTooShort : PreviewProblem {
        override val code = "description"
    }

    data object NoCategory : PreviewProblem {
        override val code = "category"
    }

    data object NoLocation : PreviewProblem {
        override val code = "location"
    }

    /** The category's attributes did not load: OLX would refuse a required one the seller never saw. */
    data object DetailsFailed : PreviewProblem {
        override val code = "details_failed"
    }

    data class Attribute(val item: OlxAttributeState) : PreviewProblem {
        override val code: String
            get() = if (item.error != null) {
                "attribute_invalid:${item.attribute.code}"
            } else {
                "attribute_missing:${item.attribute.code}"
            }
    }
}

/** The screen without its view model: everything it draws comes in as [state] and the text states. */
@Composable
@OptIn(ExperimentalFoundationApi::class)
internal fun PreviewAdScreenContent(
    state: PreviewAdContract.PreviewAdState,
    titleState: TextFieldState,
    descriptionState: TextFieldState,
    descriptionDictationLanguageTag: String?,
    onEvent: (PreviewAdEvent) -> Unit,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onChangeLocationClick: () -> Unit,
    onConnectOlxClick: (source: String) -> Unit,
    onPublishConfirmationRequested: () -> Unit,
    onTargetAccountRowClick: () -> Unit,
    showImagesPreview: (List<String>, Int) -> Unit,
    scrollState: ScrollState = rememberScrollState(),
    showBackButton: Boolean = true,
) {
    val isConnected = state.isSessionResolved && !state.isGuest

    // @Composable reads of TextFieldState.text trigger recomposition on change.
    val titleText = titleState.text
    val descText = descriptionState.text
    val problems = buildList {
        if (titleText.trim().length < TitleMinLength) add(PreviewProblem.TitleTooShort)
        if (descText.trim().length < DescriptionMinLength) add(PreviewProblem.DescriptionTooShort)
        if (isConnected) {
            if (state.selectedCategory == null) add(PreviewProblem.NoCategory)
            if (state.location == null && !state.locationLoading) add(PreviewProblem.NoLocation)
            if (state.selectedCategory != null && state.attributesLoadState == AttributesLoadState.Failed) {
                add(PreviewProblem.DetailsFailed)
            }
            for (item in state.attributeItems) {
                if (item.error != null || (item.attribute.validationRules.required && item.selectedValues.isEmpty())) {
                    add(PreviewProblem.Attribute(item))
                }
            }
        }
    }
    // The checks above pass vacuously until the attributes and the detected city are in: an
    // empty attribute list has no missing required one. Publish waits for both.
    val isLoadingDetails = isConnected && (
        state.locationLoading ||
            (state.selectedCategory != null && state.attributesLoadState == AttributesLoadState.Loading)
        )
    val aiPicks = if (isConnected) state.aiPicks else emptyList()

    val problemCodes = problems.map { it.code }
    LaunchedEffect(problemCodes, isConnected, isLoadingDetails) {
        if (isConnected && !isLoadingDetails && problemCodes.isNotEmpty()) {
            // A title being typed passes through "too short": only a problem that stays is counted.
            delay(ProblemsShownSettleMillis)
            onEvent(PreviewAdEvent.ProblemsShown(problemCodes))
        }
    }

    // SIR-86: the fields a regeneration or a polish changed carry "Updated". A result already on
    // screen when the preview opened is not marked again.
    val revisionOnOpen = remember { state.changedFieldsRevision }
    val updatedFields = if (state.changedFieldsRevision != revisionOnOpen) state.changedFields else emptySet()

    val hapticFeedback = LocalHapticFeedback.current
    var openSheet by remember { mutableStateOf<PreviewSheet?>(null) }
    var autoOpenAttributeCode by remember { mutableStateOf<String?>(null) }
    var autoOpenAttributeRequest by remember { mutableStateOf(0) }
    val coroutineScope = rememberCoroutineScope()
    val invalidAttributeBringIntoViewRequester = remember { BringIntoViewRequester() }
    val problemsBringIntoViewRequester = remember { BringIntoViewRequester() }
    // Compose 1.13.0-alpha crashes on iOS when a focused text field leaves composition
    // (TextFieldDecoratorModifierNode.disposeInputSession, Crashlytics 98f22a15), so every
    // exit from this screen drops focus first. Remove once Compose fixes it.
    val dismissKeyboard = rememberKeyboardDismissAction()

    LaunchedEffect(autoOpenAttributeRequest) {
        if (autoOpenAttributeRequest > 0) {
            invalidAttributeBringIntoViewRequester.bringIntoView()
        }
    }

    val openTextSheet: (ListingField) -> Unit = { field ->
        dismissKeyboard()
        onEvent(PreviewAdEvent.TextEditOpened(field))
        openSheet = if (field == ListingField.Title) PreviewSheet.Title else PreviewSheet.Description
    }
    val openAttribute: (String) -> Unit = { code ->
        dismissKeyboard()
        autoOpenAttributeCode = code
        autoOpenAttributeRequest += 1
    }
    val onLocationClick: () -> Unit = {
        dismissKeyboard()
        onChangeLocationClick()
    }
    val onFix: (PreviewProblem) -> Unit = { problem ->
        when (problem) {
            PreviewProblem.TitleTooShort -> openTextSheet(ListingField.Title)
            PreviewProblem.DescriptionTooShort -> openTextSheet(ListingField.Description)
            PreviewProblem.NoCategory -> {
                dismissKeyboard()
                onEvent(PreviewAdEvent.OnChangeCategoryClick)
            }

            PreviewProblem.NoLocation -> onLocationClick()
            PreviewProblem.DetailsFailed -> onEvent(PreviewAdEvent.RetryAttributes)
            is PreviewProblem.Attribute -> openAttribute(problem.item.attribute.code)
        }
    }

    if (state.showGuestConnectPrompt) {
        GuestConnectPromptSheet(
            onConnect = {
                onEvent(PreviewAdEvent.GuestConnectPromptAnswered("connect"))
                dismissKeyboard()
                onConnectOlxClick("preview_prompt")
            },
            onNotNow = { onEvent(PreviewAdEvent.GuestConnectPromptAnswered("not_now")) },
            onDismiss = { onEvent(PreviewAdEvent.GuestConnectPromptAnswered("dismissed")) },
        )
    }

    // Landscape tablets and desktop: the photos stay on the left while the seller edits the
    // fields on the right, with Publish under them. Narrower windows keep the one centred column.
    val isTwoPane = isExpandedWidthWindow()
    // One column scrolls under the status bar: the problems group stops below it, with a gap.
    val density = LocalDensity.current
    val problemsTopGapPx = with(density) {
        (if (isTwoPane) 0 else WindowInsets.statusBars.getTop(density)) + AppDimens.Spacing.xl3.roundToPx()
    }

    val sheetContent: @Composable (PreviewSheet, close: () -> Unit) -> Unit = { sheet, close ->
        when (sheet) {
            PreviewSheet.Title -> TextEditSheet(
                label = stringResource(Res.string.ad_title_label),
                textState = titleState,
                maxCharacters = TitleMaxLength,
                lineLimits = TextFieldLineLimits.MultiLine(maxHeightInLines = 4),
                field = DictationField.Title,
                languageTag = descriptionDictationLanguageTag,
                readOnly = state.isPolishingDescription,
                onEvent = onEvent,
                onDone = close,
            )

            PreviewSheet.Description -> TextEditSheet(
                label = stringResource(Res.string.ad_description_label),
                textState = descriptionState,
                maxCharacters = DescriptionMaxLength,
                lineLimits = TextFieldLineLimits.MultiLine(minHeightInLines = 4, maxHeightInLines = 12),
                field = DictationField.Description,
                languageTag = descriptionDictationLanguageTag,
                readOnly = state.isUpdatingListing,
                onEvent = onEvent,
                onDone = close,
                // The same sheet the AI pill opens, swapped in place of this one.
                onPolish = {
                    dismissKeyboard()
                    onEvent(PreviewAdEvent.ImproveSheetOpened(source = "description_sheet"))
                    openSheet = PreviewSheet.Improve
                },
            )

            PreviewSheet.Improve -> ImproveListingSheet(
                instruction = state.polishInstruction,
                isUpdatingListing = state.isUpdatingListing,
                onEvent = onEvent,
                onPolish = {
                    close()
                    onEvent(PreviewAdEvent.PolishDescription)
                },
                onRegenerate = {
                    close()
                    onEvent(PreviewAdEvent.RegenerateDescription)
                },
            )
        }
    }

    // On a phone the sheet is a bottom sheet. Two panes open it over the photo, so the fields
    // stay in sight while the seller types.
    val currentSheet = openSheet
    if (currentSheet != null && !isTwoPane) {
        PreviewBottomSheet(onClosed = { openSheet = null }) { close -> sheetContent(currentSheet, close) }
    }

    val bottomBar: @Composable (Modifier) -> Unit = { barModifier ->
        Column(
            modifier = barModifier
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = AppDimens.Spacing.xl3)
                .padding(bottom = AppDimens.Spacing.m),
        ) {
            if (state.isSessionResolved && state.isGuest) {
                GuestCopyDock(
                    title = titleText.toString(),
                    description = descText.toString(),
                    copyParams = state.copyParams,
                    onEvent = onEvent,
                    onOpenOlx = {
                        onEvent(PreviewAdEvent.OpenOlxClicked)
                        openUrl(state.openOlxUrl)
                    },
                    onConnect = {
                        dismissKeyboard()
                        onConnectOlxClick("preview_cta")
                    },
                )
            } else if (state.isSessionResolved && state.isUpdatingListing) {
                // A regeneration or a polish is about to change what would be posted.
                AppButton(
                    modifier = Modifier.fillMaxWidth().testTag("preview_ad_publish_button"),
                    text = stringResource(Res.string.publish_updating_listing),
                    enabled = false,
                    onClick = {},
                )
            } else if (state.isSessionResolved) {
                val isValid = problems.isEmpty()
                AppButton(
                    modifier = Modifier.fillMaxWidth().testTag("preview_ad_publish_button"),
                    style = if (isValid) AppButtonDefaults.success() else AppButtonDefaults.primary(),
                    text = if (isValid) {
                        stringResource(Res.string.publish_on_olx)
                    } else {
                        stringResource(Res.string.publish_errors, problems.size)
                    },
                    trailingIcon = painterResource(Res.drawable.ic_arrow_right),
                    enabled = !isLoadingDetails,
                    onClick = {
                        if (!isValid && !screenshotMode) {
                            hapticFeedback.performErrorFeedback()
                            dismissKeyboard()
                            coroutineScope.launch {
                                problemsBringIntoViewRequester.bringIntoView(
                                    Rect(0f, -problemsTopGapPx.toFloat(), 1f, 1f),
                                )
                            }
                        } else {
                            hapticFeedback.performSuccessFeedback()
                            dismissKeyboard()
                            onPublishConfirmationRequested()
                        }
                    },
                )
            }
        }
    }

    val fields: @Composable ColumnScope.() -> Unit = {
        if (isConnected && problems.isNotEmpty()) {
            ProblemsGroup(
                problems = problems,
                onFix = onFix,
                modifier = Modifier
                    .bringIntoViewRequester(problemsBringIntoViewRequester)
                    .testTag("preview_ad_problems"),
            )
        }

        if (aiPicks.isNotEmpty()) {
            AiPicksGroup(
                picks = aiPicks,
                onLooksRight = { onEvent(PreviewAdEvent.AiPickConfirmed(it)) },
                onChange = openAttribute,
            )
        }

        // SIR-86: what a polish or a regeneration is about to rewrite is locked until it lands.
        ListingTextCard(
            label = stringResource(Res.string.ad_title_label),
            text = titleText.toString(),
            textStyle = AppTheme.typography.title,
            copyField = "title",
            copyParams = state.copyParams,
            isUpdated = ListingField.Title in updatedFields,
            onEvent = onEvent,
            onClick = { if (!state.isPolishingDescription) openTextSheet(ListingField.Title) },
            modifier = rewriteEffects(ListingField.Title, isRewriting = state.isPolishingDescription, state = state)
                .testTag("preview_ad_title_card"),
        )

        ListingTextCard(
            label = stringResource(Res.string.ad_description_label),
            text = descText.toString(),
            textStyle = AppTheme.typography.body,
            copyField = "description",
            copyParams = state.copyParams,
            isUpdated = ListingField.Description in updatedFields,
            onEvent = onEvent,
            onClick = { if (!state.isUpdatingListing) openTextSheet(ListingField.Description) },
            modifier = rewriteEffects(ListingField.Description, isRewriting = state.isUpdatingListing, state = state)
                .testTag("preview_ad_description_card"),
            footer = {
                VoteIcons(
                    selectedVote = state.selectedVote,
                    onVote = { onEvent(PreviewAdEvent.VoteGeneratedContent(it)) },
                    modifier = Modifier
                        .align(Alignment.End)
                        .padding(horizontal = AppDimens.Spacing.s),
                )
            },
        )

        PriceSection(
            state = state,
            isUpdated = ListingField.Price in updatedFields,
            onEvent = onEvent,
            modifier = rewriteEffects(ListingField.Price, isRewriting = state.isPolishingDescription, state = state),
        )

        if (isConnected) {
            OnOlxCard(
                state = state,
                isCategoryUpdated = ListingField.Category in updatedFields,
                aiPickCodes = aiPicks.mapTo(HashSet()) { it.attribute.code },
                onEvent = onEvent,
                onCategoryClick = {
                    dismissKeyboard()
                    onEvent(PreviewAdEvent.OnChangeCategoryClick)
                },
                onLocationClick = onLocationClick,
                onAccountClick = {
                    dismissKeyboard()
                    onTargetAccountRowClick()
                },
                autoOpenAttributeCode = autoOpenAttributeCode,
                autoOpenAttributeRequest = autoOpenAttributeRequest,
                autoOpenAttributeModifier = Modifier.bringIntoViewRequester(invalidAttributeBringIntoViewRequester),
                modifier = rewriteEffects(ListingField.Category, isRewriting = false, state = state),
            )
        }
    }

    val hero: @Composable (Modifier) -> Unit = { heroModifier ->
        PreviewHero(
            state = state,
            isTwoPane = isTwoPane,
            showBackButton = showBackButton,
            onBack = {
                dismissKeyboard()
                onBack()
            },
            onImproveClick = {
                dismissKeyboard()
                onEvent(PreviewAdEvent.ImproveSheetOpened(source = "ai_pill"))
                openSheet = PreviewSheet.Improve
            },
            onImageClick = {
                dismissKeyboard()
                showImagesPreview(state.images, it)
            },
            modifier = heroModifier,
        )
    }

    AppScaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag("preview_ad_screen")
            .dismissKeyboardOnTapOutside(dismissKeyboard),
        // One column draws its photo behind the status bar; two panes keep both below it.
        contentWindowInsets = if (isTwoPane) {
            WindowInsets.safeDrawing
        } else {
            WindowInsets.safeDrawing.exclude(WindowInsets.statusBars)
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (!isTwoPane) bottomBar(Modifier.centeredContentWidth())
        },
    ) { paddingValues ->
        if (isTwoPane) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .consumeWindowInsets(paddingValues)
                    .centeredTwoPaneWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(AppDimens.Spacing.xl3),
                ) {
                    hero(Modifier.fillMaxSize())
                    if (currentSheet != null) {
                        PaneSheet(onClosed = { openSheet = null }) { close -> sheetContent(currentSheet, close) }
                    }
                }
                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("preview_ad_scrollable_content")
                            .dismissKeyboardOnVerticalDrag(dismissKeyboard)
                            .verticalScroll(scrollState)
                            .padding(AppDimens.Spacing.xl3),
                        verticalArrangement = Arrangement.spacedBy(AppDimens.Spacing.xl),
                        content = fields,
                    )
                    bottomBar(Modifier.fillMaxWidth())
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .padding(paddingValues)
                    .consumeWindowInsets(paddingValues)
                    .testTag("preview_ad_scrollable_content")
                    .dismissKeyboardOnVerticalDrag(dismissKeyboard)
                    .verticalScroll(scrollState)
                    .centeredContentWidth()
                    .padding(bottom = AppDimens.Spacing.xl3),
                verticalArrangement = Arrangement.spacedBy(AppDimens.Spacing.xl3),
            ) {
                hero(Modifier.fillMaxWidth().aspectRatio(HeroAspectRatio))
                Column(
                    modifier = Modifier.padding(horizontal = AppDimens.Spacing.xl3),
                    verticalArrangement = Arrangement.spacedBy(AppDimens.Spacing.xl),
                    content = fields,
                )
            }
        }
    }
}

private const val HeroAspectRatio = 4f / 3f
private const val TitleMaxLength = 140
private const val DescriptionMaxLength = 9000
private const val ProblemsShownSettleMillis = 1500L

/**
 * The photos with their controls on a shared grid: back and the AI pill at the top, the time the
 * listing took and the photo count at the bottom. Every control is 48dp tall.
 */
@Composable
private fun PreviewHero(
    state: PreviewAdContract.PreviewAdState,
    isTwoPane: Boolean,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onImproveClick: () -> Unit,
    onImageClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier) {
        // The modifier's size wins over the carousel's phone height.
        ImagesCarousel(
            images = state.images,
            onImageClick = onImageClick,
            shape = if (isTwoPane) {
                RoundedCornerShape(AppDimens.BorderRadius.xl9)
            } else {
                RoundedCornerShape(
                    bottomStart = AppDimens.BorderRadius.xl9,
                    bottomEnd = AppDimens.BorderRadius.xl9,
                )
            },
            counterAlignment = Alignment.BottomEnd,
            // The count says "1/3" already, and a long "Ready in" chip would run into the dots.
            showPageDots = false,
            modifier = Modifier.fillMaxSize(),
        )
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                // One column draws the photo under the status bar; the controls stay below it.
                .then(if (isTwoPane) Modifier else Modifier.statusBarsPadding())
                .padding(AppDimens.Spacing.xl3),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (showBackButton) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(AppDimens.Size.xl12)
                        .background(PhotoControlScrim, CircleShape)
                        .testTag("preview_ad_back_button"),
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_arrow_left),
                        contentDescription = stringResource(Res.string.back),
                        tint = Color.White,
                    )
                }
            }
            Spacer(modifier = Modifier.weight(1f))
            AiPill(
                isLoading = state.isUpdatingListing,
                onClick = onImproveClick,
                modifier = Modifier.testTag("preview_ad_ai_pill"),
            )
        }
        // 0 means no generation ran in this flow (reopened from Recent, or a process-death
        // restore); formatFriendlyElapsedTime would floor it to "1 second".
        if (state.generationElapsedMs > 0) {
            Pill(
                text = stringResource(
                    Res.string.preview_ready_in,
                    formatFriendlyElapsedTime(state.generationElapsedMs),
                ),
                iconResource = Res.drawable.ic_circle_check_big,
                color = Color.White,
                bgColor = Color.Black.copy(alpha = 0.45f),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(AppDimens.Spacing.xl3),
            )
        }
    }
}

private val PhotoControlScrim = Color.Black.copy(alpha = 0.35f)

/** Opens "Improve the listing": polish and regenerate rewrite the whole listing, so they sit on the photo. */
@Composable
private fun AiPill(
    isLoading: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        enabled = !isLoading,
        shape = CircleShape,
        color = PhotoControlScrim,
        contentColor = Color.White,
        modifier = modifier.height(AppDimens.Size.xl12),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = AppDimens.Spacing.xl3),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppDimens.Spacing.s),
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(AppDimens.Size.xl5),
                    strokeWidth = AppDimens.BorderWidth.l,
                    color = Color.White,
                )
            } else {
                Icon(
                    painter = painterResource(Res.drawable.ic_wand_sparkles),
                    contentDescription = null,
                    modifier = Modifier.size(AppDimens.Size.xl5),
                )
            }
            Text(
                text = stringResource(Res.string.preview_ai_pill),
                style = AppTheme.typography.body,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

/** "Before you publish": only what stops the publish, each with the button that fixes it. */
@Composable
private fun ProblemsGroup(
    problems: List<PreviewProblem>,
    onFix: (PreviewProblem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val warning = AppTheme.colors.warning
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(warning.copy(alpha = 0.12f))
            .padding(vertical = AppDimens.Spacing.m),
    ) {
        Text(
            text = stringResource(Res.string.preview_problems_title),
            style = AppTheme.typography.label,
            fontWeight = FontWeight.SemiBold,
            color = warning,
            modifier = Modifier.padding(horizontal = AppDimens.Spacing.xl3, vertical = AppDimens.Spacing.s),
        )
        problems.forEach { problem ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = AppDimens.Spacing.xl3, end = AppDimens.Spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppDimens.Spacing.m),
            ) {
                Icon(
                    painter = problem.icon(),
                    contentDescription = null,
                    tint = warning,
                    modifier = Modifier.size(AppDimens.Size.xl5),
                )
                Text(
                    text = problem.text(),
                    style = AppTheme.typography.body,
                    fontWeight = FontWeight.Medium,
                    color = AppTheme.colors.onSurface,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = { onFix(problem) }) {
                    Text(text = problem.fixLabel(), fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun PreviewProblem.text(): String = when (this) {
    PreviewProblem.TitleTooShort -> stringResource(Res.string.validation_error_title_too_short)
    PreviewProblem.DescriptionTooShort -> stringResource(Res.string.validation_error_desc_too_short)
    PreviewProblem.NoCategory -> stringResource(Res.string.validation_error_no_category)
    PreviewProblem.NoLocation -> stringResource(Res.string.validation_error_no_location)
    PreviewProblem.DetailsFailed -> stringResource(Res.string.error_attributes_load_failed)
    is PreviewProblem.Attribute -> {
        val error = item.error
        if (error != null) "${item.attribute.label}: ${error.toDisplayString()}" else item.attribute.label
    }
}

@Composable
private fun PreviewProblem.fixLabel(): String = when (this) {
    PreviewProblem.TitleTooShort, PreviewProblem.DescriptionTooShort -> stringResource(Res.string.change_button)
    PreviewProblem.DetailsFailed -> stringResource(Res.string.retry)
    is PreviewProblem.Attribute ->
        stringResource(if (item.error != null) Res.string.change_button else Res.string.preview_fix_pick)

    PreviewProblem.NoCategory, PreviewProblem.NoLocation -> stringResource(Res.string.preview_fix_pick)
}

@Composable
private fun PreviewProblem.icon(): Painter = when (this) {
    PreviewProblem.NoLocation -> rememberVectorPainter(Icons.Default.LocationOn)
    PreviewProblem.NoCategory -> painterResource(Res.drawable.ic_layout_grid)
    PreviewProblem.TitleTooShort, PreviewProblem.DescriptionTooShort -> painterResource(Res.drawable.ic_pen_line)
    PreviewProblem.DetailsFailed, is PreviewProblem.Attribute -> painterResource(Res.drawable.ic_circle_alert)
}

/**
 * SIR-219: values the AI filled but was unsure about. They are information, not errors: calm
 * colour, never counted in Publish. "Looks right" removes one; "Change" opens its picker.
 */
@Composable
private fun AiPicksGroup(
    picks: List<OlxAttributeState>,
    onLooksRight: (String) -> Unit,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tone = AppTheme.colors.primary
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(tone.copy(alpha = 0.08f))
            .animateContentSize()
            .padding(vertical = AppDimens.Spacing.m)
            .testTag("preview_ad_ai_picks"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = AppDimens.Spacing.xl3, vertical = AppDimens.Spacing.s),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppDimens.Spacing.s),
        ) {
            Icon(
                painter = painterResource(Res.drawable.ic_sparkles),
                contentDescription = null,
                tint = tone,
                modifier = Modifier.size(AppDimens.Size.xl4),
            )
            Text(
                text = stringResource(Res.string.preview_ai_picks_title),
                style = AppTheme.typography.label,
                fontWeight = FontWeight.SemiBold,
                color = tone,
            )
        }
        picks.forEach { item ->
            key(item.attribute.code) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = AppDimens.Spacing.xl3, end = AppDimens.Spacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.attribute.label,
                            style = AppTheme.typography.caption,
                            color = AppTheme.colors.onSurfaceMuted,
                        )
                        Text(
                            text = item.selectedValues.joinToString { it.label },
                            style = AppTheme.typography.body,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    TextButton(onClick = { onLooksRight(item.attribute.code) }) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_check),
                            contentDescription = null,
                            modifier = Modifier.size(AppDimens.Size.xl4),
                        )
                        Spacer(modifier = Modifier.width(AppDimens.Spacing.xs))
                        Text(text = stringResource(Res.string.preview_ai_pick_looks_right), fontWeight = FontWeight.SemiBold)
                    }
                    TextButton(onClick = { onChange(item.attribute.code) }) {
                        Text(text = stringResource(Res.string.change_button))
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewSectionCard(
    label: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    labelTrailing: (@Composable () -> Unit)? = null,
    headerTrailing: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val body: @Composable ColumnScope.() -> Unit = {
        Column(modifier = Modifier.padding(vertical = AppDimens.Spacing.xl3)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AppDimens.Spacing.xl3),
                horizontalArrangement = Arrangement.spacedBy(AppDimens.Spacing.m),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(AppDimens.Spacing.s),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = label,
                        style = AppTheme.typography.subTitle,
                        fontWeight = FontWeight.SemiBold,
                    )
                    labelTrailing?.invoke()
                }
                headerTrailing?.invoke()
            }

            content()
        }
    }
    if (onClick != null) {
        Card(modifier = modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, onClick = onClick, content = body)
    } else {
        Card(modifier = modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, content = body)
    }
}

/** "Updated": a regeneration or a polish changed this field. */
@Composable
private fun UpdatedTag(modifier: Modifier = Modifier) {
    Pill(
        text = stringResource(Res.string.preview_field_updated),
        iconResource = Res.drawable.ic_sparkles,
        color = AppTheme.colors.primary,
        modifier = modifier,
    )
}

/**
 * The title or the description as text, with Copy. A tap opens its sheet to edit: the field, the
 * counter and Dictate live there, so the screen stays short.
 */
@Composable
private fun ListingTextCard(
    label: String,
    text: String,
    textStyle: TextStyle,
    copyField: String,
    copyParams: Map<String, Any>,
    isUpdated: Boolean,
    onEvent: (PreviewAdEvent) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    footer: (@Composable ColumnScope.() -> Unit)? = null,
) {
    PreviewSectionCard(
        label = label,
        modifier = modifier,
        onClick = onClick,
        labelTrailing = {
            Icon(
                painter = painterResource(Res.drawable.ic_pen_line),
                contentDescription = null,
                tint = AppTheme.colors.onSurfaceMuted,
                modifier = Modifier.size(AppDimens.Size.xl4),
            )
        },
        headerTrailing = {
            if (isUpdated) UpdatedTag()
            CopyPill(
                value = text,
                field = copyField,
                extraParams = copyParams + ("source" to "card"),
                onCopied = { onEvent(PreviewAdEvent.ListingCopied) },
                onFeedbackFinished = { onEvent(PreviewAdEvent.CopyFeedbackFinished) },
            )
        },
    ) {
        Text(
            text = text,
            style = textStyle,
            fontWeight = if (textStyle == AppTheme.typography.title) FontWeight.SemiBold else null,
            modifier = Modifier
                .padding(horizontal = AppDimens.Spacing.xl3)
                .padding(top = AppDimens.Spacing.m),
        )
        footer?.invoke(this)
    }
}

/** The Helpful / Not helpful vote, as two small icons. Tapping the selected one clears it. */
@Composable
private fun VoteIcons(
    selectedVote: GeneratedContentVote?,
    onVote: (GeneratedContentVote) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier) {
        IconButton(onClick = { onVote(GeneratedContentVote.Up) }) {
            Icon(
                painter = painterResource(Res.drawable.ic_thumbs_up),
                contentDescription = stringResource(Res.string.vote_up_label),
                tint = if (selectedVote == GeneratedContentVote.Up) AppTheme.colors.success else AppTheme.colors.onSurfaceMuted,
                modifier = Modifier.size(AppDimens.Size.xl5),
            )
        }
        IconButton(onClick = { onVote(GeneratedContentVote.Down) }) {
            Icon(
                painter = painterResource(Res.drawable.ic_thumbs_down),
                contentDescription = stringResource(Res.string.vote_down_label),
                tint = if (selectedVote == GeneratedContentVote.Down) AppTheme.colors.error else AppTheme.colors.onSurfaceMuted,
                modifier = Modifier.size(AppDimens.Size.xl5),
            )
        }
    }
}

/** The price field and its slider, with the analytics of how the seller set it. */
@Composable
private fun PriceSection(
    state: PreviewAdContract.PreviewAdState,
    isUpdated: Boolean,
    onEvent: (PreviewAdEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val priceTextFieldState = rememberTextFieldState(state.price.roundToInt().toString())
    val isPriceFocused = remember { mutableStateOf(false) }

    LaunchedEffect(null) {
        snapshotFlow {
            priceTextFieldState.text
        }
            .distinctUntilChanged()
            .map { it.toString().toFloatOrNull() }
            .filterNotNull()
            .collect {
                onEvent(PreviewAdEvent.OnPriceChanged(it))
                // The slider and a polish set the text too, but never while the field has focus.
                if (isPriceFocused.value) onEvent(PreviewAdEvent.PriceEdited("typed"))
            }
    }

    // A polish sets a new price; the field keeps its own text otherwise.
    LaunchedEffect(state.priceRevision) {
        if (state.priceRevision > 0) {
            priceTextFieldState.setTextAndPlaceCursorAtEnd(state.price.roundToInt().toString())
        }
    }

    AdPriceCard(
        priceTextFieldState = priceTextFieldState,
        minPrice = state.minPrice,
        maxPrice = state.maxPrice,
        currency = state.currency,
        copyParams = state.copyParams + ("source" to "card"),
        readOnly = state.isPolishingDescription,
        isUpdated = isUpdated,
        onFocusChanged = { isPriceFocused.value = it },
        onSliderFinished = { onEvent(PreviewAdEvent.PriceEdited("slider")) },
        modifier = modifier,
    )
}

@Composable
private fun AdPriceCard(
    priceTextFieldState: TextFieldState,
    minPrice: Float,
    maxPrice: Float,
    currency: OlxCurrency,
    copyParams: Map<String, Any> = emptyMap(),
    readOnly: Boolean = false,
    isUpdated: Boolean = false,
    onFocusChanged: (Boolean) -> Unit = {},
    onSliderFinished: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val textStyle = AppTheme.typography.headline
    val price = remember(priceTextFieldState.text) {
        (priceTextFieldState.text.toString().toFloatOrNull()
            ?: ((maxPrice + minPrice) / 2f))
            .coerceIn(minPrice, maxPrice)
    }
    PreviewSectionCard(
        label = stringResource(Res.string.ad_your_price),
        modifier = modifier,
        headerTrailing = {
            if (isUpdated) UpdatedTag()
            // A whole number, as the field shows it: OLX's price field has no use for "1500.0".
            CopyPill(
                value = price.roundToLong().toString(),
                field = "price",
                extraParams = copyParams,
            )
        },
    ) {
        ProvideTextStyle(textStyle) {
            TransparentInput(
                state = priceTextFieldState,
                modifier = Modifier.onFocusChanged { onFocusChanged(it.isFocused) },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done,
                ),
                lineLimits = TextFieldLineLimits.SingleLine,
                readOnly = readOnly,
                inputTransformation = DigitOnlyInputTransformation,
                outputTransformation = ThousandSeparatorOutputTransformation,
                suffix = {
                    Text(
                        text = currency.displayLabel(),
                        style = textStyle,
                        modifier = Modifier.padding(start = AppDimens.Spacing.xs),
                    )
                },
            )
        }

        Slider(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AppDimens.Spacing.xl3),
            enabled = !readOnly,
            value = price,
            onValueChange = {
                priceTextFieldState.setTextAndPlaceCursorAtEnd(
                    snapToSliderStep(it, minPrice, maxPrice).toString()
                )
            },
            onValueChangeFinished = onSliderFinished,
            valueRange = minPrice..maxPrice,
        )

        Text(
            modifier = Modifier.padding(horizontal = AppDimens.Spacing.xl3),
            text = stringResource(
                Res.string.ad_price_ai_estimated_range,
                currency.format(minPrice),
                currency.format(maxPrice),
            ),
            style = AppTheme.typography.caption,
            color = AppTheme.colors.onSurfaceMuted,
        )
    }
}

/**
 * Rounds a dragged price to a round step so the slider lands on 9 500, not 9 521. The step is the
 * 1, 2 or 5 times a power of ten nearest to a fiftieth of the range: 100 for a 950–10 000 range.
 */
private fun snapToSliderStep(value: Float, minPrice: Float, maxPrice: Float): Int {
    val rough = (maxPrice - minPrice) / 50f
    if (rough < 1f) return value.fastRoundToInt()
    val magnitude = 10f.pow(floor(log10(rough)))
    val step = when {
        rough / magnitude < 2f -> magnitude
        rough / magnitude < 5f -> magnitude * 2
        else -> magnitude * 5
    }
    return ((value / step).roundToInt() * step).coerceIn(minPrice, maxPrice).fastRoundToInt()
}

/**
 * Everything OLX needs besides the text, in one list: the account (2+ accounts only, SIR-83), the
 * category, every attribute and the location. Each row opens its picker.
 */
@Composable
private fun OnOlxCard(
    state: PreviewAdContract.PreviewAdState,
    isCategoryUpdated: Boolean,
    aiPickCodes: Set<String>,
    onEvent: (PreviewAdEvent) -> Unit,
    onCategoryClick: () -> Unit,
    onLocationClick: () -> Unit,
    onAccountClick: () -> Unit,
    autoOpenAttributeCode: String?,
    autoOpenAttributeRequest: Int,
    autoOpenAttributeModifier: Modifier,
    modifier: Modifier = Modifier,
) {
    PreviewSectionCard(
        label = stringResource(Res.string.preview_on_olx_title),
        modifier = modifier,
    ) {
        Spacer(modifier = Modifier.height(AppDimens.Spacing.m))

        val targetAccount = state.targetAccount
        if (state.showTargetAccountRow && targetAccount != null) {
            OlxRow(
                label = stringResource(Res.string.publish_target_account_label),
                onClick = onAccountClick,
                modifier = Modifier.testTag("preview_ad_target_account_row"),
            ) {
                PublishTargetAccountValue(account = targetAccount)
            }
            HorizontalDivider()
        }

        OlxRow(
            label = stringResource(Res.string.ad_category_label),
            labelTrailing = if (isCategoryUpdated) {
                { UpdatedTag() }
            } else {
                null
            },
            // A polish of a different item picks the category itself.
            onClick = if (state.isPolishingDescription) null else onCategoryClick,
            modifier = Modifier.testTag("preview_ad_category_row"),
        ) {
            Text(text = state.categoryLabel)
        }
        HorizontalDivider()

        if (state.attributeItems.isNotEmpty()) {
            state.attributeItems.forEach { item ->
                key(item.attribute.code) {
                    val shouldAutoOpen = item.attribute.code == autoOpenAttributeCode
                    AttributeItem(
                        attribute = item.attribute,
                        selectedValues = item.selectedValues,
                        onSelectionChange = { values ->
                            onEvent(
                                PreviewAdEvent.AttributeValueChanged(
                                    attributeCode = item.attribute.code,
                                    values = values,
                                )
                            )
                        },
                        validationError = item.error,
                        autoOpenRequest = if (shouldAutoOpen) autoOpenAttributeRequest else 0,
                        labelTrailing = if (item.attribute.code in aiPickCodes) {
                            { AiPickMark() }
                        } else {
                            null
                        },
                        modifier = if (shouldAutoOpen) autoOpenAttributeModifier else Modifier,
                    )
                }
            }
        } else if (state.attributesLoadState == AttributesLoadState.Failed) {
            // The seller sees on the list itself that the category's details are missing, not
            // only in the load-time snackbar they may have missed.
            Cell(
                transparent = true,
                headline = {
                    Text(
                        text = stringResource(Res.string.error_attributes_load_failed),
                        color = AppTheme.colors.error,
                    )
                },
                trailing = {
                    TextButton(
                        onClick = { onEvent(PreviewAdEvent.RetryAttributes) },
                        modifier = Modifier.testTag("preview_ad_attributes_retry"),
                    ) {
                        Text(text = stringResource(Res.string.retry))
                    }
                },
            )
            HorizontalDivider()
        }

        OlxRow(
            label = stringResource(Res.string.ad_location_label),
            onClick = onLocationClick,
            modifier = Modifier.testTag("preview_ad_location_card"),
        ) {
            when {
                state.locationLoading -> Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(AppDimens.Spacing.m),
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(AppDimens.Size.xl4))
                    Text(
                        text = stringResource(Res.string.location_detecting),
                        color = AppTheme.colors.onSurfaceMuted,
                    )
                }

                state.location != null -> Text(text = state.location.displayName)

                else -> Text(
                    text = stringResource(Res.string.location_not_available),
                    color = AppTheme.colors.onSurfaceMuted,
                )
            }
        }
    }
}

/** A row of the "On OLX" list, laid out like the attribute rows around it. */
@Composable
private fun OlxRow(
    label: String,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    labelTrailing: (@Composable () -> Unit)? = null,
    value: @Composable () -> Unit,
) {
    Cell(
        transparent = true,
        modifier = modifier,
        overline = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(AppDimens.Spacing.m),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(text = label)
                labelTrailing?.invoke()
            }
        },
        headline = value,
        trailing = {
            Icon(
                painter = painterResource(Res.drawable.ic_chevron_right),
                contentDescription = null,
                tint = AppTheme.colors.onSurfaceMuted,
            )
        },
        onClick = onClick,
    )
}

/** SIR-219: the attribute is an AI pick, the same one "Picked by AI" lists above. */
@Composable
private fun AiPickMark() {
    Pill(
        text = stringResource(Res.string.preview_ai_pick_mark),
        iconResource = Res.drawable.ic_sparkles,
        color = AppTheme.colors.primary,
    )
}

@Composable
private fun PublishTargetAccountValue(account: PublishTargetAccount) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppDimens.Spacing.m),
    ) {
        AppAvatar(
            avatarUrl = account.avatarUrl,
            fallbackInitial = account.name.trim().firstOrNull()?.uppercase() ?: "?",
            size = AppDimens.Size.xl8,
            useGradientBackground = false,
            initialStyle = AppTheme.typography.body,
        )
        Text(
            text = account.name.ifBlank { stringResource(Res.string.publish_target_account_fallback_name) },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        if (account.isBusiness) {
            Pill(
                text = stringResource(Res.string.account_business_badge),
                iconResource = Res.drawable.ic_user,
                color = AppTheme.colors.onSecondaryContainer,
            )
        }
    }
}

// Copy events carry the listing's generation id and the guest flag, so a copy joins its
// generation in BigQuery and guest copies are countable without the user property.
private val PreviewAdContract.PreviewAdState.copyParams: Map<String, Any>
    get() = mapOf("generation_id" to generationId, "is_guest" to isGuest)

/**
 * The guest's bottom bar: a guest copies the listing into OLX by hand, so the two copy buttons
 * take the thumb zone. "Open OLX" goes to the market's site (the home page: the posting form's
 * path could not be verified per market, see OlxCountry.websiteUrl).
 */
@Composable
private fun GuestCopyDock(
    title: String,
    description: String,
    copyParams: Map<String, Any>,
    onEvent: (PreviewAdEvent) -> Unit,
    onOpenOlx: () -> Unit,
    onConnect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dockParams = copyParams + ("source" to "dock")
    Column(
        modifier = modifier.fillMaxWidth().testTag("preview_ad_guest_dock"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(AppDimens.Spacing.m),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CopyButton(
                label = stringResource(Res.string.preview_copy_title),
                value = title,
                field = "title",
                extraParams = dockParams,
                onEvent = onEvent,
                modifier = Modifier.weight(1f),
            )
            CopyButton(
                label = stringResource(Res.string.preview_copy_description),
                value = description,
                field = "description",
                extraParams = dockParams,
                onEvent = onEvent,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = onOpenOlx,
                modifier = Modifier
                    .size(AppDimens.Size.xl12)
                    .background(AppTheme.colors.surfaceLow, CircleShape),
            ) {
                Icon(
                    painter = painterResource(Res.drawable.ic_share_2),
                    contentDescription = stringResource(Res.string.guest_open_olx),
                    tint = AppTheme.colors.primary,
                )
            }
        }
        TextButton(onClick = onConnect) {
            Text(text = stringResource(Res.string.guest_connect_olx_cta), fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun CopyButton(
    label: String,
    value: String,
    field: String,
    extraParams: Map<String, Any>,
    onEvent: (PreviewAdEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val copy = rememberCopyAction(
        value = value,
        field = field,
        eventName = AnalyticsEvents.AD_CONTENT_COPIED,
        extraParams = extraParams,
        onCopied = { onEvent(PreviewAdEvent.ListingCopied) },
        onFeedbackFinished = { onEvent(PreviewAdEvent.CopyFeedbackFinished) },
    )
    val contentColor = AppTheme.colors.onPrimary
    // Two of these share a phone's width with the Open OLX button. AppButton's label wraps there
    // ("Сипаттаманы көшіру" in Kazakh), so this one keeps a single line and shrinks its text.
    Button(
        onClick = copy.copy,
        modifier = modifier.height(AppDimens.Size.xl12),
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (copy.copied) AppTheme.colors.success else AppTheme.colors.primary,
            contentColor = contentColor,
        ),
        contentPadding = PaddingValues(horizontal = AppDimens.Spacing.xl),
    ) {
        BasicText(
            text = if (copy.copied) stringResource(Res.string.copy_pill_copied) else label,
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 11.sp, maxFontSize = 15.sp),
            style = AppTheme.typography.body.copy(color = contentColor, fontWeight = FontWeight.SemiBold),
        )
    }
}

/** Whether the copy feedback is showing, and the action that copies. */
private class CopyAction(val copied: Boolean, val copy: () -> Unit)

/**
 * Copies [value], logs [eventName] with `field` and [extraParams], and shows "Copied" for a moment.
 * [onFeedbackFinished] runs once the feedback is gone - see PreviewAdEvent.CopyFeedbackFinished.
 */
@Composable
private fun rememberCopyAction(
    value: String,
    field: String,
    eventName: String,
    extraParams: Map<String, Any>,
    onCopied: () -> Unit,
    onFeedbackFinished: () -> Unit,
): CopyAction {
    val clipboard = LocalClipboardManager.current
    val analytics: Analytics = koinInject()
    val scope = rememberCoroutineScope()
    var copied by remember { mutableStateOf(false) }

    if (copied) {
        LaunchedEffect(Unit) {
            delay(1400L.milliseconds)
            copied = false
            onFeedbackFinished()
        }
    }

    return CopyAction(copied = copied) {
        scope.launch {
            clipboard.setText(AnnotatedString(value))
            copied = true
            onCopied()
            analytics.logEvent(eventName, mapOf("field" to field) + extraParams)
        }
    }
}

@Composable
fun CopyPill(
    value: String,
    field: String,
    modifier: Modifier = Modifier,
    label: String = stringResource(Res.string.copy_pill_default),
    eventName: String = AnalyticsEvents.AD_CONTENT_COPIED,
    extraParams: Map<String, Any> = emptyMap(),
    onCopied: () -> Unit = {},
    onFeedbackFinished: () -> Unit = {},
) {
    val copy = rememberCopyAction(
        value = value,
        field = field,
        eventName = eventName,
        extraParams = extraParams,
        onCopied = onCopied,
        onFeedbackFinished = onFeedbackFinished,
    )
    Pill(
        bgColor = if (copy.copied) AppTheme.colors.success.copy(alpha = 0.18f) else AppTheme.colors.surfaceLow,
        color = if (copy.copied) AppTheme.colors.success else AppTheme.colors.primary,
        onClick = copy.copy,
        text = if (copy.copied) stringResource(Res.string.copy_pill_copied) else label,
        iconResource = if (copy.copied) Res.drawable.ic_circle_check_big else Res.drawable.ic_copy,
        modifier = modifier,
    )
}

private const val HighlightFadeMillis = 1000

/**
 * SIR-86: a shimmer over the card of [field] while [isRewriting], and a tint that fades out over
 * [HighlightFadeMillis] each time a regeneration or a polish changed it.
 */
@Composable
private fun rewriteEffects(
    field: ListingField,
    isRewriting: Boolean,
    state: PreviewAdContract.PreviewAdState,
): Modifier {
    val shape = MaterialTheme.shapes.large
    val tint = AppTheme.colors.primary
    val highlight = remember { Animatable(0f) }
    // The result already on screen when this card appeared is not highlighted again.
    val revisionOnAppear = remember { state.changedFieldsRevision }
    LaunchedEffect(state.changedFieldsRevision) {
        if (state.changedFieldsRevision != revisionOnAppear && field in state.changedFields) {
            highlight.snapTo(1f)
            highlight.animateTo(0f, tween(HighlightFadeMillis, easing = FastOutLinearInEasing))
        }
    }
    return Modifier
        .shimmer(visible = isRewriting, color = tint.copy(alpha = 0.16f), shape = shape)
        .drawWithContent {
            drawContent()
            val alpha = highlight.value
            if (alpha > 0f) {
                drawOutline(shape.createOutline(size, layoutDirection, this), tint.copy(alpha = 0.24f * alpha))
            }
        }
}

/**
 * A preview sheet on a phone. [content] gets the close action, which drops focus first: a
 * focused field that leaves composition crashes Compose on iOS (see PreviewAdScreenContent).
 */
@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun PreviewBottomSheet(
    onClosed: () -> Unit,
    content: @Composable (close: () -> Unit) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    ModalBottomSheet(onDismissRequest = onClosed, sheetState = sheetState) {
        val dismissKeyboard = rememberKeyboardDismissAction()
        // A swipe down or a tap on the scrim hides the sheet without the close action.
        LaunchedEffect(sheetState) {
            snapshotFlow { sheetState.targetValue }.collect {
                if (it == SheetValue.Hidden) dismissKeyboard()
            }
        }
        content {
            dismissKeyboard()
            scope.launch { sheetState.hide() }.invokeOnCompletion { onClosed() }
        }
    }
}

/** A preview sheet in the photo pane of a wide window, over the photo, so the fields stay in sight. */
@Composable
private fun BoxScope.PaneSheet(
    onClosed: () -> Unit,
    content: @Composable (close: () -> Unit) -> Unit,
) {
    val dismissKeyboard = rememberKeyboardDismissAction()
    val close = {
        dismissKeyboard()
        onClosed()
    }
    NavigationBackHandler(
        state = rememberNavigationEventState(currentInfo = NavigationEventInfo.None),
        isBackEnabled = true,
        onBackCompleted = close,
    )
    Box(
        modifier = Modifier
            .matchParentSize()
            .clip(RoundedCornerShape(AppDimens.BorderRadius.xl9))
            .background(Color.Black.copy(alpha = 0.32f))
            .clickable(interactionSource = null, indication = null, onClick = close),
    )
    Surface(
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .padding(AppDimens.Spacing.m),
        shape = RoundedCornerShape(AppDimens.BorderRadius.xl9),
        color = AppTheme.colors.surface,
        tonalElevation = AppDimens.Spacing.xs,
        shadowElevation = AppDimens.Spacing.m,
    ) {
        Column(modifier = Modifier.padding(top = AppDimens.Spacing.xl5)) {
            content(close)
        }
    }
}

/**
 * The title or description, with its counter and Dictate (SIR-85). It edits the screen's own
 * field state, so every keystroke is already the listing. A sheet is its own window above the
 * screen's snackbar, so a dictation error shows here, under the field.
 */
@Composable
private fun TextEditSheet(
    label: String,
    textState: TextFieldState,
    maxCharacters: Int,
    lineLimits: TextFieldLineLimits,
    field: DictationField,
    languageTag: String?,
    readOnly: Boolean,
    onEvent: (PreviewAdEvent) -> Unit,
    onDone: () -> Unit,
    onPolish: (() -> Unit)? = null,
) {
    var dictationError by remember { mutableStateOf<SpeechToTextError?>(null) }
    val speechToText = rememberSpeechToText(
        languageTag = languageTag,
        onResult = { onEvent(PreviewAdEvent.TextDictated(field, it)) },
        onError = {
            // An unsupported language hides the mic instead.
            if (it != SpeechToTextError.LanguageUnsupported) dictationError = it
            onEvent(PreviewAdEvent.DictationFailed(field, it))
        },
    )
    val isListening = speechToText?.isListening == true
    LaunchedEffect(isListening) {
        if (isListening) dictationError = null
    }
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        if (!readOnly) focusRequester.requestFocus()
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = AppDimens.Spacing.xl5)
            .padding(bottom = AppDimens.Spacing.xl5),
        verticalArrangement = Arrangement.spacedBy(AppDimens.Spacing.xl),
    ) {
        Text(
            text = label,
            style = AppTheme.typography.headline,
            color = AppTheme.colors.onBackground,
        )
        TransparentInput(
            state = textState,
            modifier = Modifier
                .focusRequester(focusRequester)
                .border(
                    width = AppDimens.BorderWidth.s,
                    color = AppTheme.colors.outlineVariant,
                    shape = TextFieldDefaults.shape,
                ),
            maxCharacters = maxCharacters,
            lineLimits = lineLimits,
            readOnly = readOnly,
        )
        dictationError?.let {
            Text(
                text = stringResource(it.messageRes),
                style = AppTheme.typography.caption,
                color = AppTheme.colors.error,
            )
        }
        if (speechToText != null) {
            ListeningStrip(speechToText = speechToText)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (speechToText != null) {
                DictatePill(
                    speechToText = speechToText,
                    enabled = !readOnly,
                    modifier = Modifier.testTag("preview_ad_dictate_pill"),
                )
            }
            if (onPolish != null) {
                if (speechToText != null) Spacer(modifier = Modifier.width(AppDimens.Spacing.s))
                Pill(
                    text = stringResource(Res.string.polish_pill),
                    iconResource = Res.drawable.ic_wand_sparkles,
                    color = if (readOnly) AppTheme.colors.onSurfaceMuted else AppTheme.colors.primary,
                    onClick = if (readOnly) {
                        null
                    } else {
                        {
                            speechToText?.stop()
                            onPolish()
                        }
                    },
                    modifier = Modifier.testTag("preview_ad_polish_pill"),
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            AppButton(
                text = stringResource(Res.string.preview_sheet_done),
                onClick = {
                    speechToText?.stop()
                    onDone()
                },
                // AppButton fills the width it is given; the row leaves it the rest of the line.
                modifier = Modifier.width(IntrinsicSize.Max).testTag("preview_ad_sheet_done"),
            )
        }
    }
}

/**
 * SIR-86, behind the AI pill: both actions rewrite the whole listing (title, description, price,
 * category). The instruction is dictated in the device language: the seller is talking to the
 * app, not writing the listing.
 */
@Composable
private fun ImproveListingSheet(
    instruction: String,
    isUpdatingListing: Boolean,
    onEvent: (PreviewAdEvent) -> Unit,
    onPolish: () -> Unit,
    onRegenerate: () -> Unit,
) {
    var dictationError by remember { mutableStateOf<SpeechToTextError?>(null) }
    val speechToText = rememberSpeechToText(
        languageTag = null,
        onResult = { onEvent(PreviewAdEvent.TextDictated(DictationField.PolishInstruction, it)) },
        onError = {
            // An unsupported language hides the mic instead.
            if (it != SpeechToTextError.LanguageUnsupported) dictationError = it
            onEvent(PreviewAdEvent.DictationFailed(DictationField.PolishInstruction, it))
        },
    )
    val isListening = speechToText?.isListening == true
    LaunchedEffect(isListening) {
        if (isListening) dictationError = null
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = AppDimens.Spacing.xl5)
            .padding(bottom = AppDimens.Spacing.xl5)
            .testTag("preview_ad_improve_sheet"),
        verticalArrangement = Arrangement.spacedBy(AppDimens.Spacing.xl),
    ) {
        Text(
            text = stringResource(Res.string.improve_sheet_title),
            style = AppTheme.typography.headline,
            color = AppTheme.colors.onBackground,
        )
        Input(
            value = instruction,
            onValueChange = { onEvent(PreviewAdEvent.PolishInstructionChanged(it)) },
            modifier = Modifier.fillMaxWidth(),
            placeholder = stringResource(Res.string.polish_sheet_placeholder),
            supportingText = dictationError?.let { stringResource(it.messageRes) },
            singleLine = false,
            minLines = 2,
            maxLines = 6,
            trailingIcon = speechToText?.let { stt ->
                {
                    IconButton(onClick = { if (stt.isListening) stt.stop() else stt.start() }) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_mic),
                            contentDescription = stringResource(
                                if (isListening) Res.string.dictate_pill_listening else Res.string.dictate_pill,
                            ),
                            tint = if (isListening) AppTheme.colors.error else AppTheme.colors.primary,
                        )
                    }
                }
            },
        )
        if (speechToText != null) {
            ListeningStrip(speechToText = speechToText)
        }
        Column(verticalArrangement = Arrangement.spacedBy(AppDimens.Spacing.s)) {
            AppButton(
                modifier = Modifier.fillMaxWidth().testTag("preview_ad_polish_button"),
                text = stringResource(Res.string.improve_sheet_polish),
                leadingIcon = painterResource(Res.drawable.ic_wand_sparkles),
                enabled = instruction.isNotBlank() && !isListening && !isUpdatingListing,
                onClick = onPolish,
            )
            AppButton(
                modifier = Modifier.fillMaxWidth().testTag("preview_ad_regenerate_button"),
                style = AppButtonDefaults.ghost(),
                text = stringResource(Res.string.improve_sheet_regenerate),
                leadingIcon = painterResource(Res.drawable.ic_refresh_cw),
                enabled = !isListening && !isUpdatingListing,
                onClick = {
                    speechToText?.stop()
                    onRegenerate()
                },
            )
        }
    }
}


@Composable
private fun ValidationError.toDisplayString(): String = when (this) {
    ValidationError.Required -> stringResource(Res.string.error_attr_required)
    ValidationError.MustBeNumeric -> stringResource(Res.string.error_attr_must_be_numeric)
    is ValidationError.BelowMinimum -> stringResource(Res.string.error_attr_below_minimum, min)
    is ValidationError.AboveMaximum -> stringResource(Res.string.error_attr_above_maximum, max)
    is ValidationError.InvalidSelection -> stringResource(Res.string.error_attr_invalid_selection)
    ValidationError.MultipleValuesNotAllowed -> stringResource(Res.string.error_attr_multiple_values_not_allowed)
}

// region Previews

@PreviewLightDark
@Composable
private fun AdPriceCardMidPreview() {
    AppTheme {
        Surface {
            AdPriceCard(
                priceTextFieldState = rememberTextFieldState("25500"),
                minPrice = 1000f,
                maxPrice = 50000f,
                currency = OlxCurrency.Default,
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun ProblemsGroupPreview() {
    AppTheme {
        Surface(color = AppTheme.colors.background) {
            ProblemsGroup(
                problems = listOf(PreviewProblem.TitleTooShort, PreviewProblem.NoLocation),
                onFix = {},
                modifier = Modifier.padding(AppDimens.Spacing.xl3),
            )
        }
    }
}

// endregion
