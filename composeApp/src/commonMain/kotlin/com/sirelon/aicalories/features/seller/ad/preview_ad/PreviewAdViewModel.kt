package com.sirelon.sellsnap.features.seller.ad.preview_ad

import com.sirelon.sellsnap.features.seller.ad.AiFilledAttribute
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.sirelon.sellsnap.analytics.Analytics
import com.sirelon.sellsnap.analytics.AnalyticsEvents
import com.sirelon.sellsnap.analytics.reportShownError
import com.sirelon.sellsnap.features.common.presentation.BaseViewModel
import com.sirelon.sellsnap.features.review.ReviewPromptCoordinator
import com.sirelon.sellsnap.features.review.ReviewPromptTrigger
import com.sirelon.sellsnap.features.seller.ad.AdFlowTimerStore
import com.sirelon.sellsnap.features.seller.ad.AdvertisementWithAttributes
import com.sirelon.sellsnap.features.seller.ad.ScreenshotPlaceholderAccount
import com.sirelon.sellsnap.features.seller.ad.data.PostAdvertRequestMapper
import com.sirelon.sellsnap.features.seller.ad.generation_log.AdGenerationAttempt
import com.sirelon.sellsnap.features.seller.ad.generation_log.AdGenerationLogRepository
import com.sirelon.sellsnap.features.seller.ad.screenshotMode
import com.sirelon.sellsnap.features.seller.ad.preview_ad.PreviewAdContract.AttributesLoadState
import com.sirelon.sellsnap.features.seller.ad.preview_ad.PreviewAdContract.PreviewAdEffect
import com.sirelon.sellsnap.features.seller.ad.preview_ad.PreviewAdContract.PreviewAdEffect.ShowMessage
import com.sirelon.sellsnap.features.seller.ad.preview_ad.PreviewAdContract.PreviewAdEvent
import com.sirelon.sellsnap.features.seller.ad.preview_ad.PreviewAdContract.PreviewAdEvent.CategorySelected
import com.sirelon.sellsnap.features.seller.ad.preview_ad.PreviewAdContract.PreviewAdEvent.FetchLocation
import com.sirelon.sellsnap.features.seller.ad.preview_ad.PreviewAdContract.PreviewAdEvent.Publish
import com.sirelon.sellsnap.features.seller.ad.preview_ad.PreviewAdContract.PreviewAdEvent.RegenerateDescription
import com.sirelon.sellsnap.features.seller.ad.preview_ad.PreviewAdContract.PreviewAdEvent.VoteGeneratedContent
import com.sirelon.sellsnap.features.seller.ad.preview_ad.PreviewAdContract.PreviewAdState
import com.sirelon.sellsnap.features.seller.ad.publish_success.AdvertStatus
import com.sirelon.sellsnap.features.seller.ad.publish_success.PublishSuccessData
import com.sirelon.sellsnap.features.seller.auth.data.OlxAccountRecord
import com.sirelon.sellsnap.features.seller.auth.data.OlxAccountState
import com.sirelon.sellsnap.features.seller.auth.data.OlxAccountsRecord
import com.sirelon.sellsnap.features.seller.auth.data.OlxApiClient
import com.sirelon.sellsnap.features.seller.auth.data.PostAdvertRequest
import com.sirelon.sellsnap.features.seller.auth.data.PostAdvertResult
import com.sirelon.sellsnap.features.seller.auth.data.OlxAuthRepository
import com.sirelon.sellsnap.features.seller.auth.data.OlxCountryStore
import com.sirelon.sellsnap.features.seller.auth.domain.OlxApiError
import com.sirelon.sellsnap.features.seller.auth.domain.OlxApiException
import com.sirelon.sellsnap.features.seller.auth.domain.SellerSessionMode
import com.sirelon.sellsnap.features.seller.auth.domain.analyticsReason
import com.sirelon.sellsnap.features.seller.categories.data.CategoriesRepository
import com.sirelon.sellsnap.features.seller.categories.data.UnsupportedOlxCategoryException
import com.sirelon.sellsnap.features.seller.categories.domain.AttributeInputType
import com.sirelon.sellsnap.features.seller.categories.domain.AttributeValidationResult
import com.sirelon.sellsnap.features.seller.categories.domain.AttributeValidator
import com.sirelon.sellsnap.features.seller.categories.domain.OlxAttributeValue
import com.sirelon.sellsnap.features.seller.categories.domain.OlxCategory
import com.sirelon.sellsnap.features.seller.currency.data.CurrencyRepository
import com.sirelon.sellsnap.features.seller.currency.domain.OlxCurrency
import com.sirelon.sellsnap.features.seller.drafts.DraftsRepository
import com.sirelon.sellsnap.features.seller.location.data.LocationRepository
import com.sirelon.sellsnap.features.seller.my_ads.data.AdvertOutcomeStore
import com.sirelon.sellsnap.features.seller.openai.AD_GENERATION_MODEL_ID
import com.sirelon.sellsnap.features.seller.openai.AdAnalysis
import com.sirelon.sellsnap.features.seller.openai.AD_GENERATION_PROMPT_VERSION
import com.sirelon.sellsnap.features.seller.profile.data.SellerAccountRepository
import com.sirelon.sellsnap.features.seller.openai.OpenAIClient
import com.sirelon.sellsnap.generated.resources.Res
import com.sirelon.sellsnap.generated.resources.action_reconnect_target_account
import com.sirelon.sellsnap.generated.resources.error_attributes_load_failed
import com.sirelon.sellsnap.generated.resources.error_category_not_supported
import com.sirelon.sellsnap.generated.resources.error_category_suggestion_failed
import com.sirelon.sellsnap.generated.resources.error_location_fetch_failed
import com.sirelon.sellsnap.generated.resources.error_publish_account_mismatch
import com.sirelon.sellsnap.generated.resources.error_publish_failed
import com.sirelon.sellsnap.generated.resources.error_publish_rejected_by_olx
import com.sirelon.sellsnap.generated.resources.error_publish_missing_category_or_location
import com.sirelon.sellsnap.generated.resources.error_publish_missing_contact_name
import com.sirelon.sellsnap.generated.resources.error_publish_needs_reconnect
import com.sirelon.sellsnap.generated.resources.publish_target_account_fallback_name
import com.sirelon.sellsnap.generated.resources.error_regenerate_description_failed
import com.sirelon.sellsnap.generated.resources.validation_error_desc_too_short
import com.sirelon.sellsnap.generated.resources.validation_error_title_too_short
import com.aallam.openai.api.response.ResponseId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.time.Clock
import kotlin.uuid.Uuid
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.jetbrains.compose.resources.getString
import com.sirelon.sellsnap.features.media.analyticsCode
import com.sirelon.sellsnap.features.media.appendDictatedText
import com.sirelon.sellsnap.features.media.isDefect
import com.sirelon.sellsnap.generated.resources.error_polish_failed

private const val PreviewAdSavedStateKey = "preview_ad_saved_state"
private const val AnalyticsScreenCode = "preview_ad"

/** SIR-122: one entry in [PreviewAdViewModel.removedImages] - [index] is where [url] sat in
 * [PreviewAdContract.PreviewAdState.images] before it was removed. */
private data class RemovedImage(val url: String, val index: Int)

/** SIR-133: the seller's edits as they are written into the draft - see [PreviewAdViewModel.persistDraft]. */
private data class DraftEdit(
    val title: String,
    val description: String,
    val state: DraftStateEdit,
)

/**
 * The parts of [PreviewAdContract.PreviewAdState] a draft keeps. Attributes are code and values
 * only: an item's `error` changes on validation, and that is not an edit.
 */
private data class DraftStateEdit(
    val price: Float,
    val images: List<String>,
    val attributeValues: List<Pair<String, List<OlxAttributeValue>>>,
    val selectedCategoryId: Int?,
    val attemptId: String?,
    val conversationResponseId: String?,
    val aiFilledAttributes: Map<String, AiFilledAttribute>,
)

class PreviewAdViewModel internal constructor(
    private val filledAdvertisement: AdvertisementWithAttributes,
    private val categoriesRepository: CategoriesRepository,
    private val locationRepository: LocationRepository,
    private val olxApiClient: OlxApiClient,
    private val currencyRepository: CurrencyRepository,
    private val attributeValidator: AttributeValidator,
    private val authRepository: OlxAuthRepository,
    // SIR-83: source of the active account for the "Publish to" row/picker and the pre-publish
    // identity assertion (D6). `olxCountryStore` is read synchronously (see OlxCountryStore.current)
    // rather than reactively - country is app-global and does not change while this screen is open.
    private val accountRepository: SellerAccountRepository,
    private val olxCountryStore: OlxCountryStore,
    private val adFlowTimerStore: AdFlowTimerStore,
    private val savedStateHandle: SavedStateHandle,
    private val json: Json,
    private val analytics: Analytics,
    private val openAiClient: OpenAIClient,
    private val adGenerationLogRepository: AdGenerationLogRepository,
    // SIR-102: records the AI's price range against the advert id at publish time. Without the
    // suggestion on file, the "did it sell, and for how much?" answer collected later has nothing
    // to be compared against, and the suggested -> published -> achieved chain cannot be
    // reconstructed retroactively.
    private val advertOutcomeStore: AdvertOutcomeStore,
    // Counts successful publishes and records that a publish failed this session - the two inputs
    // the store-review gate cannot get anywhere else, since this is the only place that knows a
    // POST landed. See ReviewPromptGate.
    private val reviewPromptCoordinator: ReviewPromptCoordinator,
    // SIR-133: holds this listing's draft, keyed by `generationSessionId`. It follows the seller's
    // edits while the preview is open and is deleted once the listing is published.
    private val draftsRepository: DraftsRepository,
    // SIR-133: outlives this ViewModel for the one draft write onCleared may still owe - see
    // flushPendingDraftEdit. viewModelScope is already cancelled by then.
    private val applicationScope: CoroutineScope,
) : BaseViewModel<PreviewAdState, PreviewAdEvent, PreviewAdEffect>() {

    private val advertisement = filledAdvertisement.advertisement
    private val restoredSavedState = readSavedState()
    private val generationSessionId = filledAdvertisement.generationSessionId ?: Uuid.random().toString()

    // On every event of this listing's life, so copies, votes, regenerations and the publish join
    // the generation's own events in BigQuery. See AnalyticsEvents.AD_GENERATION_STARTED.
    private val generationParams: Map<String, Any> get() = mapOf("generation_id" to generationSessionId)

    // SIR-219: a regeneration or a polish starts only from the "Improve the listing" sheet.
    private val rewriteParams: Map<String, Any> get() = generationParams + mapOf("source" to "improve_sheet")

    // What the seller last set, else the model's suggestion. `advertisement.suggestedPrice` itself
    // stays the model's number: publish records it against the published price.
    private val initialPrice =
        restoredSavedState.price ?: filledAdvertisement.sellerPrice ?: advertisement.suggestedPrice

    val titleState = TextFieldState(restoredSavedState.title ?: advertisement.title)
    val descriptionState = TextFieldState(restoredSavedState.description ?: advertisement.description)

    // SIR-85: the description is written in the listing's language, so it is dictated in it too.
    // Country is app-global and fixed while this screen is open.
    // SIR-86: the price the AI last suggested, to tell whether the price on screen was set by hand.
    private var aiSuggestedPrice = advertisement.suggestedPrice
    // The price the last polish set, until the seller edits it; and whether the price that polish
    // replaced had been set by hand. Together they show whether sellers set their price back.
    private var polishedPrice: Float? = null
    private var priceWasHandSetBeforePolish = false

    val descriptionDictationLanguageTag: String? = olxCountryStore.current.speechLanguageTag

    // A SharedFlow, not a StateFlow: picking the category already shown has to fetch its
    // attributes again, because updateSelectedCategory has just cleared them.
    private val selectedCategoryId = MutableSharedFlow<Int>(replay = 1)
    private val publishSuccessData = MutableStateFlow(restoredSavedState.publishSuccessData)
    // From the saved state, else from the draft: a reopened draft whose publish may have landed
    // has to ask OLX before posting again, exactly like a process-death restore.
    private var publishExternalId: String? =
        restoredSavedState.publishExternalId ?: filledAdvertisement.publishExternalId
    private var publishJob: Job? = null
    private var draftSyncJob: Job? = null
    // The newest edit the sync stream has seen, and the one the draft last received. They differ
    // while an edit is younger than the debounce - the case flushPendingDraftEdit covers.
    private var latestDraftEdit: DraftEdit? = null
    private var persistedDraftEdit: DraftEdit? = null
    private var nonGuestSetupStarted = false
    private var currencyLoadStarted = false
    // A category the seller already has - from the saved state, else from the draft - is kept over
    // the suggestion the current title would produce on open.
    private val initialCategoryId = restoredSavedState.selectedCategoryId ?: filledAdvertisement.selectedCategoryId
    // Also set by a polish that names a different item: it picks the category and fills the
    // attributes itself, so the title it writes must not start a second suggestion.
    private var skipRestoredTitleSuggestion = initialCategoryId != null
    private var attributesLoadedLogged = false
    private var attributesRetryPending = false
    private var unresolvedCategoryId: Int? = null

    // SIR-122: a small undo stack for RemoveImage, most-recent removal last. Not part of the
    // saved state - dropped along with the rest of the ViewModel once the flow moves on, which is
    // fine since undo only needs to survive this sheet being open.
    private val removedImages = mutableListOf<RemovedImage>()

    // One preview is one listing: the review gate counts it once and decides once, however many
    // times the copy pills are tapped. Not saved - a ViewModel recreated after process death is
    // allowed to count the same listing again, which can only make the ask slightly earlier.
    private var listingCopyCounted = false
    private var copyReviewDecided = false

    // SIR-219: what this preview has already logged, so a field that flips back and forth is
    // counted once.
    private val loggedPriceInputs = mutableSetOf<String>()
    private val loggedProblemTypes = mutableSetOf<String>()
    private val loggedAttributeChanges = mutableSetOf<String>()
    private var aiPicksShownLogged = false

    init {
        combine(
            state,
            snapshotFlow { titleState.text.toString() },
            snapshotFlow { descriptionState.text.toString() },
            publishSuccessData,
        ) { snapshot, title, description, successData ->
            toSavedState(snapshot, title, description, successData)
        }
            .drop(1)
            .distinctUntilChanged()
            .onEach { savedStateHandle[PreviewAdSavedStateKey] = json.encodeToString(it) }
            .launchIn(viewModelScope)

        draftSyncJob = combine(
            snapshotFlow { titleState.text.toString() },
            snapshotFlow { descriptionState.text.toString() },
            state.map { snapshot ->
                DraftStateEdit(
                    price = snapshot.price,
                    images = snapshot.images,
                    attributeValues = snapshot.attributeItems.map { it.attribute.code to it.selectedValues },
                    selectedCategoryId = snapshot.selectedCategory?.id,
                    attemptId = snapshot.currentAttemptId,
                    conversationResponseId = snapshot.conversationResponseId,
                    aiFilledAttributes = snapshot.aiFilledAttributes,
                )
            }.distinctUntilChanged(),
            ::DraftEdit,
        )
            .onEach { latestDraftEdit = it }
            .debounce(500L)
            .onEach { edit ->
                runCatching { persistDraft(edit) }.onFailure { if (it is CancellationException) throw it }
            }
            .launchIn(viewModelScope)

        viewModelScope.launch {
            initialCategoryId?.let { restoreCategory(it) }

            val savedLocation = restoredSavedState.location ?: locationRepository.getSavedLocation()
            if (savedLocation != null) {
                setState { it.copy(location = savedLocation) }
            }

            val isGuest = authRepository.currentSession().mode == SellerSessionMode.Guest
            setState { it.copy(isGuest = isGuest, isSessionResolved = true) }
            if (!isGuest) {
                loadDefaultCurrency()
                startNonGuestSetup()
            }
        }

        authRepository.sessionModeFlow
            .onEach { mode ->
                val isGuest = mode == SellerSessionMode.Guest
                setState { it.copy(isGuest = isGuest) }
                if (!isGuest) {
                    loadDefaultCurrency()
                    startNonGuestSetup()
                }
            }
            .launchIn(viewModelScope)
    }

    private suspend fun loadDefaultCurrency() {
        if (currencyLoadStarted) return
        currencyLoadStarted = true
        val currency = currencyRepository.getDefaultCurrency()
        setState { it.copy(currency = currency) }
    }

    private fun startNonGuestSetup() {
        if (nonGuestSetupStarted) return
        nonGuestSetupStarted = true

        accountRepository.accountsRecordFlow
            .onEach { updateAccountUiState(it) }
            .launchIn(viewModelScope)

        // The text only: TextFieldState's value also changes with the cursor, the selection and the
        // IME composition, and none of those is a new title to ask OLX about.
        snapshotFlow { titleState.text.toString() }
            .distinctUntilChanged()
            .debounce(300L)
            .filter {
                if (skipRestoredTitleSuggestion) {
                    skipRestoredTitleSuggestion = false
                    false
                } else {
                    true
                }
            }
            // As with attributes below, a failed suggestion ends only that request, not the stream.
            .flatMapLatest { title ->
                categoriesRepository.categorySuggestion(title)
                    .onEach { updateSelectedCategory(category = it) }
                    .catch { error ->
                        val unsupported = error is UnsupportedOlxCategoryException
                        reportShownError(
                            reason = if (unsupported) "category_not_supported" else "category_suggestion_failed",
                            throwable = error,
                        )
                        val message = if (unsupported) {
                            getString(Res.string.error_category_not_supported)
                        } else {
                            getString(Res.string.error_category_suggestion_failed)
                        }
                        postEffect(ShowMessage(message))
                    }
            }
            .launchIn(viewModelScope)

        // The catch sits inside flatMapLatest, so one failed fetch ends only that fetch: the next
        // category the seller picks still loads its attributes.
        selectedCategoryId
            .flatMapLatest { categoryId ->
                categoriesRepository.getAttributes(categoryId)
                    .onEach { attributes ->
                        val attributeItems = attributes.map { attribute ->
                            OlxAttributeState(
                                attribute = attribute,
                                selectedValues = restoredSavedState.attributeValues[attribute.code]
                                    ?: filledAdvertisement.filledAttributes[attribute.code].orEmpty(),
                            )
                        }
                        setState {
                            it.copy(
                                attributeItems = attributeItems,
                                attributesLoadState = AttributesLoadState.Loaded,
                            )
                        }
                        logAttributesLoaded(attributeItems)
                        logAttributesRetryOutcome(result = "success")
                    }
                    .catch { error ->
                        reportShownError(reason = "attributes_load_failed", throwable = error)
                        setState { state ->
                            state.copy(
                                attributeItems = emptyList(),
                                attributesLoadState = AttributesLoadState.Failed,
                            )
                        }
                        logAttributesRetryOutcome(result = "failed")
                        postEffect(ShowMessage(getString(Res.string.error_attributes_load_failed)))
                    }
            }
            .launchIn(viewModelScope)
    }

    override fun onCleared() {
        adFlowTimerStore.clear()
        flushPendingDraftEdit()
        super.onCleared()
    }

    /**
     * Writes an edit the debounce has not delivered yet. Closing the preview cancels
     * [draftSyncJob] with the edit still pending, so the write runs on [applicationScope]; a draft
     * that publish already deleted is left alone by [persistDraft]'s own guard.
     */
    private fun flushPendingDraftEdit() {
        val pending = latestDraftEdit ?: return
        if (pending == persistedDraftEdit) return
        applicationScope.launch { runCatching { persistDraft(pending) } }
    }

    override fun initialState() = PreviewAdState(
        categoryLabel = "",
        generationElapsedMs = adFlowTimerStore.generationElapsedMs(),
        price = initialPrice,
        minPrice = advertisement.minPrice.coerceAtMost(initialPrice),
        maxPrice = advertisement.maxPrice.coerceAtLeast(initialPrice),
        images = restoredSavedState.images ?: advertisement.images,
        location = restoredSavedState.location,
        currentAttemptId = filledAdvertisement.lastAttemptId,
        conversationResponseId = filledAdvertisement.conversationResponseId,
        aiFilledAttributes = filledAdvertisement.aiFilledAttributes,
        // Guests never load OLX's currency list, and a publish can land before it arrives.
        currency = OlxCurrency.fallbackFor(olxCountryStore.current),
        generationId = generationSessionId,
        openOlxUrl = olxCountryStore.current.websiteUrl,
    )

    override fun onEvent(event: PreviewAdEvent) {
        when (event) {
            is CategorySelected -> {
                analytics.logEvent(
                    AnalyticsEvents.AD_CATEGORY_CHANGED,
                    generationParams + mapOf("category_id" to event.category.id),
                )
                viewModelScope.launch { updateSelectedCategory(event.category) }
            }

            is PreviewAdEvent.OnPriceChanged -> {
                setState {
                    it.copy(
                        price = event.price,
                        maxPrice = it.maxPrice.coerceAtLeast(event.price),
                        minPrice = it.minPrice.coerceAtMost(event.price),
                    )
                }
                val polished = polishedPrice
                if (polished != null && event.price.roundToLong() != polished.roundToLong()) {
                    polishedPrice = null
                    analytics.logEvent(
                        AnalyticsEvents.AD_PRICE_EDITED_AFTER_POLISH,
                        mapOf(
                            "price_was_hand_set_before_polish" to priceWasHandSetBeforePolish,
                            "change_pct" to percentChange(from = polished, to = event.price),
                        ),
                    )
                }
            }

            // A city the seller already set (saved default or this draft's) wins over GPS; they
            // change it from the Location card.
            FetchLocation -> if (currentState().location == null) {
                viewModelScope.launch { fetchUserLocation() }
            } else Unit

            is PreviewAdEvent.LocationSelected -> {
                analytics.logEvent(AnalyticsEvents.AD_LOCATION_CHANGED, generationParams)
                setState { it.copy(location = event.location) }
            }

            PreviewAdEvent.OnChangeCategoryClick -> postEffect(PreviewAdEffect.GoToGategoryPicker)

            // The attribute pipeline re-runs on every emission of the same id: a SharedFlow does
            // not drop a repeated value the way a StateFlow would.
            PreviewAdEvent.RetryAttributes -> viewModelScope.launch {
                attributesRetryPending = true
                setState { it.copy(attributesLoadState = AttributesLoadState.Loading) }
                val unresolved = unresolvedCategoryId
                if (unresolved != null) {
                    // A resolved category starts the attribute load, and its outcome logs the retry.
                    if (!restoreCategory(unresolved)) {
                        logAttributesRetryOutcome(result = "failed")
                    } else if (currentState().selectedCategory == null) {
                        attributesRetryPending = false
                    }
                    return@launch
                }
                val categoryId = currentState().selectedCategory?.id ?: return@launch
                selectedCategoryId.emit(categoryId)
            }

            Publish -> {
                // OLX creates a new advert per POST - there is no idempotency key on
                // `POST /partner/adverts` (developer.olx.ua, Adverts / Create advert), so two
                // deliveries of this event are two live listings, and the confirm sheet stays
                // hit-testable through its dismiss animation. Guarding on the job rather than on
                // `isPublishing` keeps that independent of the dispatcher: `launch` marks the job
                // active synchronously, while `isPublishing` is only set once the coroutine body
                // actually runs.
                if (publishJob?.isActive == true) return
                // A regeneration or a polish is about to change what would be posted.
                if (currentState().isUpdatingListing) return
                publishJob = viewModelScope.launch { publishAdvert() }
            }

            is PreviewAdEvent.RemoveImage -> {
                // The push onto removedImages happens here, outside the setState lambda: State-
                // Flow.update() may re-invoke its lambda on a concurrent write, and a push inside
                // it would double up the undo stack for one logical removal.
                val index = currentState().images.indexOf(event.url)
                if (index != -1) {
                    removedImages.add(RemovedImage(url = event.url, index = index))
                    setState { it.copy(images = it.images - event.url, canUndoRemoveImage = true) }
                }
            }

            PreviewAdEvent.UndoRemoveImage -> {
                val restored = removedImages.removeLastOrNull()
                if (restored != null) {
                    val canUndoMore = removedImages.isNotEmpty()
                    setState {
                        val images = it.images.toMutableList().apply {
                            add(restored.index.coerceIn(0, size), restored.url)
                        }
                        it.copy(images = images, canUndoRemoveImage = canUndoMore)
                    }
                }
            }

            PreviewAdEvent.ListingCopied -> if (!listingCopyCounted) {
                listingCopyCounted = true
                // A DataStore failure must not surface from a copy tap.
                viewModelScope.launch { runCatching { reviewPromptCoordinator.onListingCopied() } }
            }

            PreviewAdEvent.CopyFeedbackFinished -> if (listingCopyCounted && !copyReviewDecided) {
                copyReviewDecided = true
                viewModelScope.launch {
                    // The connect nudge wins and is the only sheet of the two: a guest who has just
                    // been asked to connect is not also asked for a rating.
                    if (currentState().isGuest && reviewPromptCoordinator.shouldNudgeGuestToConnect()) {
                        reviewPromptCoordinator.markGuestConnectPromptShown()
                        analytics.logEvent(AnalyticsEvents.GUEST_CONNECT_PROMPT_SHOWN, generationParams)
                        setState { it.copy(showGuestConnectPrompt = true) }
                        return@launch
                    }
                    if (reviewPromptCoordinator.requestIfEligible(ReviewPromptTrigger.CopiedListing)) {
                        postEffect(PreviewAdEffect.RequestStoreReview)
                    }
                }
            }

            PreviewAdEvent.ReconnectClicked ->
                analytics.logEvent(AnalyticsEvents.RECONNECT_PROMPT_TAPPED, mapOf("source" to "publish"))

            is PreviewAdEvent.GuestConnectPromptAnswered -> {
                analytics.logEvent(
                    AnalyticsEvents.GUEST_CONNECT_PROMPT_ANSWERED,
                    generationParams + mapOf("choice" to event.choice),
                )
                setState { it.copy(showGuestConnectPrompt = false) }
            }

            PreviewAdEvent.OpenOlxClicked ->
                analytics.logEvent(AnalyticsEvents.GUEST_OPEN_OLX_TAPPED, generationParams)

            is PreviewAdEvent.SwitchAccountRequested -> viewModelScope.launch {
                accountRepository.setActiveAccount(
                    countryCode = olxCountryStore.current.code,
                    localIndex = event.localIndex,
                    fromPublishScreen = true,
                )
            }

            RegenerateDescription -> viewModelScope.launch { regenerateDescription() }

            is PreviewAdEvent.PolishInstructionChanged -> setState { it.copy(polishInstruction = event.text) }

            PreviewAdEvent.PolishDescription -> viewModelScope.launch { polishDescription() }

            is PreviewAdEvent.TextDictated -> {
                when (event.field) {
                    DictationField.Title -> titleState.setTextAndPlaceCursorAtEnd(
                        appendDictatedText(titleState.text.toString(), event.text)
                    )

                    DictationField.Description -> descriptionState.setTextAndPlaceCursorAtEnd(
                        appendDictatedText(descriptionState.text.toString(), event.text)
                    )

                    DictationField.PolishInstruction -> setState {
                        it.copy(polishInstruction = appendDictatedText(it.polishInstruction, event.text))
                    }
                }
                analytics.logEvent(
                    AnalyticsEvents.AD_TEXT_DICTATED,
                    mapOf("field" to event.field.analyticsCode),
                )
            }

            is PreviewAdEvent.DictationFailed -> {
                val error = event.error
                // Every dictating field sits in a sheet, which covers the snackbar, so the sheet
                // shows the error inline under its field.
                reportShownError(reason = "dictation_${error.analyticsCode}", recordNonFatal = error.isDefect)
            }

            is VoteGeneratedContent -> {
                // Tapping the selected thumb clears the vote; only a real selection is worth
                // an event, otherwise every undo double-counts the vote it was undoing.
                val vote = if (currentState().selectedVote == event.vote) null else event.vote
                setState { it.copy(selectedVote = vote) }
                currentState().currentAttemptId?.let { attemptId ->
                    viewModelScope.launch { adGenerationLogRepository.updateVote(attemptId, vote?.name) }
                }
                if (vote != null) {
                    analytics.logEvent(
                        AnalyticsEvents.AD_GENERATED_CONTENT_VOTED,
                        mapOf(
                            "vote" to vote.name,
                            "regeneration_count" to currentState().regenerationCount,
                            "generation_id" to generationSessionId,
                        ),
                    )
                }
            }

            is PreviewAdEvent.AttributeValueChanged -> {
                logAttributeChanged(event)
                updateAttributeValue(event)
            }

            is PreviewAdEvent.AiPickConfirmed -> {
                val ai = currentState().aiFilledAttributes[event.attributeCode]
                analytics.logEvent(
                    AnalyticsEvents.AD_AI_PICK_ANSWERED,
                    generationParams + mapOf(
                        "attribute" to event.attributeCode,
                        "answer" to "looks_right",
                        "confidence_bucket" to confidenceBucket(ai?.confidence),
                    ),
                )
                setState { it.copy(confirmedAiPicks = it.confirmedAiPicks + event.attributeCode) }
            }

            is PreviewAdEvent.ImproveSheetOpened -> analytics.logEvent(
                AnalyticsEvents.AD_IMPROVE_SHEET_OPENED,
                generationParams + mapOf("source" to event.source),
            )

            is PreviewAdEvent.TextEditOpened -> analytics.logEvent(
                AnalyticsEvents.AD_TEXT_EDIT_OPENED,
                generationParams + mapOf("field" to event.field.name.lowercase()),
            )

            is PreviewAdEvent.PriceEdited -> if (loggedPriceInputs.add(event.input)) {
                analytics.logEvent(AnalyticsEvents.AD_PRICE_EDITED, generationParams + mapOf("input" to event.input))
            }

            is PreviewAdEvent.ProblemsShown -> if (loggedProblemTypes.addAll(event.types)) {
                analytics.logEvent(
                    AnalyticsEvents.AD_PREVIEW_PROBLEMS_SHOWN,
                    generationParams + mapOf("types" to event.types.sorted().joinToString(",").take(100)),
                )
            }
        }
    }

    /**
     * SIR-219: `ad_attribute_changed` for every pick, and `ad_ai_pick_answered` when the attribute
     * was an AI pick on screen. Read before the change lands: after it, the pick is gone.
     */
    private fun logAttributeChanged(event: PreviewAdEvent.AttributeValueChanged) {
        val s = currentState()
        val bucket = confidenceBucket(s.aiFilledAttributes[event.attributeCode]?.confidence)
        // A typed attribute sends a change per keystroke: one event per attribute is the answer.
        if (loggedAttributeChanges.add(event.attributeCode)) {
            analytics.logEvent(
                AnalyticsEvents.AD_ATTRIBUTE_CHANGED,
                generationParams + mapOf("attribute" to event.attributeCode, "confidence_bucket" to bucket),
            )
        }
        val wasAiPick = s.aiPicks.any { it.attribute.code == event.attributeCode }
        val pickedSame = event.values.singleOrNull()?.code == s.aiFilledAttributes[event.attributeCode]?.value?.code
        if (wasAiPick && !pickedSame) {
            analytics.logEvent(
                AnalyticsEvents.AD_AI_PICK_ANSWERED,
                generationParams + mapOf(
                    "attribute" to event.attributeCode,
                    "answer" to "changed",
                    "confidence_bucket" to bucket,
                ),
            )
        }
    }

    private fun updateAttributeValue(event: PreviewAdEvent.AttributeValueChanged) {
        setState { currentState ->
            val index =
                currentState.attributeItems.indexOfFirst { it.attribute.code == event.attributeCode }
            if (index == -1) return@setState currentState
            val item = currentState.attributeItems[index]
            val valuesToValidate = when (item.attribute.inputType) {
                AttributeInputType.SingleSelect, AttributeInputType.MultiSelect ->
                    event.values.map { it.code }

                AttributeInputType.NumericInput, AttributeInputType.TextInput ->
                    event.values.map { it.label }
            }
            val error = (
                attributeValidator.validate(item.attribute, valuesToValidate) as? AttributeValidationResult.Invalid
                )?.reason
            val updatedItems = currentState.attributeItems.toMutableList()
            updatedItems[index] = item.copy(selectedValues = event.values, error = error)
            currentState.copy(attributeItems = updatedItems)
        }
    }

    private suspend fun fetchUserLocation() {
        setState { it.copy(locationLoading = true) }
        try {
            val location = locationRepository.fetchUserLocation()
            setState { it.copy(location = location ?: it.location, locationLoading = false) }
        } catch (e: Exception) {
            reportShownError(reason = "location_fetch_failed", throwable = e)
            setState { it.copy(locationLoading = false) }
            postEffect(ShowMessage(getString(Res.string.error_location_fetch_failed)))
        }
    }

    private suspend fun publishAdvert() {
        val s = currentState()

        val title = titleState.text.toString()
        val description = descriptionState.text.toString()
        if (title.trim().length < TitleMinLength) {
            reportShownError(reason = "title_too_short", recordNonFatal = false)
            postEffect(ShowMessage(getString(Res.string.validation_error_title_too_short)))
            return
        }
        if (description.trim().length < DescriptionMinLength) {
            reportShownError(reason = "description_too_short", recordNonFatal = false)
            postEffect(ShowMessage(getString(Res.string.validation_error_desc_too_short)))
            return
        }

        val category = s.selectedCategory
        val location = s.location
        if (category == null || location == null) {
            reportShownError(reason = "missing_category_or_location", recordNonFatal = false)
            postEffect(ShowMessage(getString(Res.string.error_publish_missing_category_or_location)))
            return
        }

        // The attribute checks below iterate `attributeItems`, so they pass vacuously while that
        // list is empty. Posting anyway is what produced the run of instant OLX rejections on
        // 2026-09-02 (`params.state` on a category whose attributes had never loaded), so refuse
        // until the fetch has actually landed - a category with genuinely zero attributes still
        // reaches Loaded and publishes normally.
        if (s.attributesLoadState != AttributesLoadState.Loaded) {
            reportShownError(reason = "attributes_not_loaded:${s.attributesLoadState.name.lowercase()}")
            postEffect(ShowMessage(getString(Res.string.error_attributes_load_failed)))
            return
        }

        val validatedItems = s.attributeItems.map { item ->
            val valuesToValidate = when (item.attribute.inputType) {
                AttributeInputType.SingleSelect, AttributeInputType.MultiSelect ->
                    item.selectedValues.map { it.code }

                AttributeInputType.NumericInput, AttributeInputType.TextInput ->
                    item.selectedValues.map { it.label }
            }
            val error = (
                attributeValidator.validate(item.attribute, valuesToValidate) as? AttributeValidationResult.Invalid
                )?.reason
            item.copy(error = error)
        }
        val invalidCodes = validatedItems.filter { it.error != null }.map { it.attribute.code }
        if (invalidCodes.isNotEmpty()) {
            reportShownError(
                reason = "attributes_invalid:${invalidCodes.joinToString(",")}",
                recordNonFatal = false,
            )
            setState { it.copy(attributeItems = validatedItems) }
            postEffect(ShowMessage(getString(Res.string.error_publish_failed)))
            return
        }

        // A city with districts (e.g. Kyiv) needs one, or OLX rejects the advert. A failed lookup
        // does not block: OLX's own `district_id` error still leads to the picker below.
        if (location.districtId == null) {
            setState { it.copy(isPublishing = true) }
            val districts = try {
                locationRepository.getCityDistricts(location)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                emptyList()
            }
            if (districts.isNotEmpty()) {
                setState { it.copy(isPublishing = false) }
                postEffect(PreviewAdEffect.PickDistrict(location))
                return
            }
        }

        // SIR-83 D6/A5: snapshot which account this screen told the seller it would publish to,
        // and the switch epoch, BEFORE the network calls below - not after. Comparing at delivery
        // time (rather than trusting the account is still the one active when postAdvert() is
        // called) is what catches a switch that happens while this publish is already in flight
        // (TRD "in-flight switch discard"), not just a token cache that was never cleared.
        val countryCode = olxCountryStore.current.code
        val targetAccount = accountRepository.activeAccountSnapshot(countryCode)
        val switchEpochBeforePublish = accountRepository.switchEpoch.value
        val accountIndex = targetAccount?.localIndex ?: -1

        analytics.logEvent(AnalyticsEvents.AD_PUBLISH_STARTED, generationParams + mapOf("account_index" to accountIndex))
        setState { it.copy(isPublishing = true) }

        try {
            val user = olxApiClient.getAuthenticatedUser()

            val switchedMidFlight = accountRepository.switchEpoch.value != switchEpochBeforePublish
            val identityMismatch = targetAccount != null &&
                targetAccount.olxUserId != null &&
                user.id != targetAccount.olxUserId
            if (switchedMidFlight || identityMismatch) {
                val accountCount = accountRepository.accountsRecordFlow.value.accounts
                    .count { it.countryCode == countryCode }
                analytics.logEvent(
                    AnalyticsEvents.PUBLISH_ACCOUNT_MISMATCH_ABORTED,
                    mapOf("account_count" to accountCount),
                )
                reportShownError(reason = "account_mismatch")
                setState { it.copy(isPublishing = false) }
                postEffect(PreviewAdEffect.PublishAccountMismatch(getString(Res.string.error_publish_account_mismatch)))
                return
            }

            val contactName = user.name
            if (contactName.isBlank()) {
                reportShownError(reason = "missing_contact_name")
                setState { it.copy(isPublishing = false) }
                postEffect(PreviewAdEffect.NavigateToProfile(getString(Res.string.error_publish_missing_contact_name)))
                return
            }
            // Non-null only if a POST for this listing already left the device - this session, or
            // one that died before it could read the response.
            val previousAttemptId = publishExternalId
            val externalId = previousAttemptId ?: mintPublishExternalId()
            val request = PostAdvertRequestMapper.map(
                title = title,
                description = description,
                category = category,
                location = location,
                images = s.images,
                price = s.price,
                currency = s.currency,
                contactName = contactName,
                attributeItems = validatedItems,
                externalId = externalId,
            )
            val data = postAdvertIdempotently(
                externalId = externalId,
                request = request,
                isRetry = previousAttemptId != null,
            )
            val successData = PublishSuccessData(
                url = data.url.orEmpty(),
                title = title,
                priceFormatted = s.currency.format(s.price),
                primaryImageUrl = s.images.firstOrNull(),
                totalElapsedMs = adFlowTimerStore.totalElapsedMs(),
                status = data.status,
                accountName = contactName,
            )
            publishSuccessData.value = successData
            // Joined, not just cancelled: a draft write still in flight would land after the delete
            // and bring the published listing back into Drafts. Guarded like the calls below - the
            // advert is already live, so a storage failure is not a failed publish.
            draftSyncJob?.cancelAndJoin()
            runCatching { draftsRepository.delete(generationSessionId) }
            latestDraftEdit = null
            // Guarded at the call site: this is opportunistic data collection sitting inside the
            // publish try/catch, and a failure here must never be reported to the seller as a
            // failed publish for an advert that is already live on OLX.
            runCatching {
                advertOutcomeStore.recordPublished(
                    advertId = data.id,
                    suggestedPrice = advertisement.suggestedPrice.roundToLong(),
                    minPrice = advertisement.minPrice.roundToLong(),
                    maxPrice = advertisement.maxPrice.roundToLong(),
                    publishedPrice = s.price.roundToLong(),
                    currency = s.currency.code,
                )
            }
            // Same guard and same reason as recordPublished above: a DataStore write failing must
            // never be reported as a failed publish for an advert that is already live.
            runCatching { reviewPromptCoordinator.onPublishSucceeded() }
            analytics.logEvent(
                AnalyticsEvents.AD_PUBLISH_SUCCEEDED,
                generationParams + mapOf("account_index" to accountIndex, "status" to publishStatusBucket(data.status)),
            )
            aiAttributeOutcomes(s.attributeItems, s.aiFilledAttributes).forEach { outcome ->
                analytics.logEvent(
                    AnalyticsEvents.AD_ATTRIBUTE_AI_OUTCOME,
                    generationParams + outcome + mapOf(
                        "country" to countryCode,
                        "category_id" to (s.selectedCategory?.id ?: -1),
                    ),
                )
            }
            s.currentAttemptId?.let { attemptId ->
                adGenerationLogRepository.markPublished(
                    attemptId = attemptId,
                    publishedAdId = data.id.toString(),
                    publishedAdUrl = data.url,
                    olxAccountId = user.id,
                )
            }
            setState { it.copy(isPublishing = false) }
            postEffect(PreviewAdEffect.PublishSuccess(successData))
        } catch (error: Throwable) {
            // Leaving the screen mid-publish cancels it; that is not a failed publish.
            if (error is CancellationException) throw error
            val olxError = (error as? OlxApiException)?.error
            reviewPromptCoordinator.onPublishFailed()
            val failureReason = publishFailureReason(error, olxError)
            analytics.logEvent(
                AnalyticsEvents.AD_PUBLISH_FAILED,
                generationParams + mapOf("account_index" to accountIndex, "reason" to failureReason),
            )
            // Same reason as ad_publish_failed, so the two events join on it.
            reportShownError(reason = failureReason, throwable = error)
            setState { it.copy(isPublishing = false) }
            when {
                olxError is OlxApiError.ValidationError && olxError.field.startsWith("contact.") ->
                    postEffect(PreviewAdEffect.NavigateToProfile(getString(Res.string.error_publish_missing_contact_name)))

                olxError is OlxApiError.ValidationError &&
                    (olxError.field == "district_id" || olxError.field.startsWith("location")) ->
                    postEffect(PreviewAdEffect.PickDistrict(location))

                // Dead active-account token (terminal refresh failure surfacing here rather than
                // as a silent background reconnect-mark): never auto-launch OAuth mid-publish,
                // just point at Profile via a distinct, named action (see PublishNeedsReconnect KDoc).
                olxError is OlxApiError.InvalidGrant || olxError is OlxApiError.InvalidToken -> {
                    val accountName = displayAccountName(targetAccount)
                    analytics.logEvent(AnalyticsEvents.RECONNECT_PROMPT_SHOWN, mapOf("source" to "publish"))
                    postEffect(
                        PreviewAdEffect.PublishNeedsReconnect(
                            message = getString(Res.string.error_publish_needs_reconnect, accountName),
                            actionLabel = getString(Res.string.action_reconnect_target_account, accountName),
                        )
                    )
                }

                // OLX's own words tell the seller what to change; the generic message does not.
                olxError is OlxApiError.ValidationError -> postEffect(
                    PreviewAdEffect.PublishFailure(
                        message = getString(Res.string.error_publish_rejected_by_olx, olxError.fieldDetail),
                        untilDismissed = true,
                    )
                )

                else -> postEffect(PreviewAdEffect.PublishFailure(getString(Res.string.error_publish_failed)))
            }
        }
    }

    /**
     * `POST adverts`, but never twice for the same listing.
     *
     * OLX applies no duplicate detection of its own, so two POSTs for one listing produce two live
     * adverts. Both checks here exist because the app cannot tell "the POST never landed" from "the
     * POST landed and the answer was lost" without asking:
     *
     *  - [isRetry]: an earlier attempt already left the device, so ask before posting at all. This
     *    is the path a process death mid-publish comes back through - the restored draft looks
     *    untouched, and only the persisted `external_id` says otherwise.
     *  - the catch: the POST itself failed in a way that can sit on top of a committed advert.
     *    Observed on iOS 3.0 as five `NSURLError -1005` failures 14-46s into the request; OLX had
     *    almost certainly taken those adverts, and the sellers republished.
     *
     * A lookup that cannot be answered leaves the original failure standing - reporting a failure
     * the seller can retry is recoverable, silently claiming success is not.
     */
    private suspend fun postAdvertIdempotently(
        externalId: String,
        request: PostAdvertRequest,
        isRetry: Boolean,
    ): PostAdvertResult {
        if (isRetry) {
            olxApiClient.findAdvertByExternalId(externalId)?.let { alreadyLive ->
                analytics.logEvent(AnalyticsEvents.AD_PUBLISH_RECONCILED, mapOf("stage" to "before_retry"))
                return alreadyLive
            }
        }

        return try {
            olxApiClient.postAdvert(request)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Throwable) {
            if (!mayHaveLanded(error)) throw error
            val landed = runCatching { olxApiClient.findAdvertByExternalId(externalId) }.getOrNull()
                ?: throw error
            analytics.logEvent(AnalyticsEvents.AD_PUBLISH_RECONCILED, mapOf("stage" to "after_failure"))
            landed
        }
    }

    /**
     * Whether [error] leaves open the possibility that OLX created the advert anyway.
     *
     * Only worth asking when the answer could be yes: a lookup costs a request against the
     * 4500-per-IP-per-5-minutes budget, and OLX telling us it refused the advert is already a
     * definitive answer.
     */
    private fun mayHaveLanded(error: Throwable): Boolean = when ((error as? OlxApiException)?.error) {
        // OLX answered and refused. The advert was never created.
        is OlxApiError.ValidationError,
        is OlxApiError.InvalidGrant,
        is OlxApiError.InvalidToken,
        is OlxApiError.InvalidClient,
        is OlxApiError.InsufficientScope,
        is OlxApiError.MissingCode,
        is OlxApiError.InvalidState,
        is OlxApiError.RateLimited,
        -> false

        // No answer at all (raw engine exception, `null` here), a transport failure, or a response
        // we could not classify - a 5xx from a proxy that had already handed the request on. Any of
        // these can sit on top of an advert that is live.
        is OlxApiError.NetworkFailure,
        is OlxApiError.Unknown,
        is OlxApiError.AuthorizationError,
        null,
        -> true
    }

    /**
     * Mints this listing's `external_id` and gets it onto disk before the POST it identifies.
     *
     * Written straight to [savedStateHandle] rather than left to the state-driven write in `init`:
     * that one lands on the next dispatch, and the id is worthless unless it is already persisted
     * when the process dies during the very POST it belongs to.
     */
    private suspend fun mintPublishExternalId(): String {
        val minted = Uuid.random().toString()
        publishExternalId = minted
        val snapshot = toSavedState(
            state = currentState(),
            title = titleState.text.toString(),
            description = descriptionState.text.toString(),
            successData = publishSuccessData.value,
        )
        savedStateHandle[PreviewAdSavedStateKey] = json.encodeToString(snapshot)
        // The draft too, for the same reason and before the same POST: a draft closed after a
        // publish whose answer was lost must come back knowing an attempt already left.
        runCatching {
            draftsRepository.get(generationSessionId)?.let { stored ->
                draftsRepository.upsert(stored.copy(listing = stored.listing.copy(publishExternalId = minted)))
            }
        }
        return minted
    }

    // Without this the event carries only `account_index`, so the cause of a publish failure is
    // recoverable only by joining Crashlytics non-fatals on timestamp - and Crashlytics samples
    // them, so most failures end up with no cause at all. Validation errors carry the rejected
    // field because that is what distinguishes "seller typed something wrong" from "OLX enforces
    // an attribute its own categories API reports as optional".
    private fun publishFailureReason(error: Throwable, olxError: OlxApiError?): String = when (olxError) {
        // Carries the field, which the shared map does not.
        is OlxApiError.ValidationError -> "validation:${olxError.field}"
        // Shipped as `network` here; the shared map says `network_failure`.
        is OlxApiError.NetworkFailure -> "network"
        // Not every throwable reaching here is wrapped - a dropped connection surfaces as the raw
        // engine exception (observed: DarwinHttpRequestException, NSURLErrorNetworkConnectionLost).
        null -> error::class.simpleName ?: "unknown"
        else -> olxError.analyticsReason
    }

    /**
     * Collapses [PostAdvertResult.status] to the four buckets `ad_publish_succeeded.status` needs
     * (SIR-118): fresh and awaiting OLX's own moderation, already visible to buyers, blocked on a
     * paid OLX package, or anything else. Status definitions are OLX's own, from the
     * `Advert statuses` section of the UA and PT partner-API specs - see the `AdvertStatus.state`
     * KDoc in `my_ads/domain/AdvertState.kt` for the full eleven-value table; PL's spec omits them.
     */
    private fun publishStatusBucket(status: AdvertStatus): String = when (status) {
        AdvertStatus.New -> "new"
        AdvertStatus.Active -> "active"
        AdvertStatus.Limited -> "limited"
        else -> "other"
    }

    private fun logAttributesRetryOutcome(result: String) {
        if (!attributesRetryPending) return
        attributesRetryPending = false
        analytics.logEvent(AnalyticsEvents.AD_PREVIEW_ATTRIBUTES_RETRY, mapOf("result" to result))
    }

    /**
     * Logs [AnalyticsEvents.AD_PREVIEW_ATTRIBUTES_LOADED] once per preview (SIR-118), the first
     * moment the validation state the seller is about to hit is fully known - before
     * [AttributesLoadState.Loaded], `attributeItems` is empty and every required-attribute check
     * would pass vacuously. Mirrors the `validationErrors` count `PreviewAdScreen` shows the
     * seller, minus the parts that cannot yet apply here (a category is always selected by this
     * point, and no attribute carries a per-item [OlxAttributeState.error] before the seller has
     * touched it).
     */
    private fun logAttributesLoaded(attributeItems: List<OlxAttributeState>) {
        if (attributesLoadedLogged) return
        attributesLoadedLogged = true
        logAiPicksShown()

        val s = currentState()
        val missingRequired = attributeItems
            .filter { it.attribute.validationRules.required && it.selectedValues.isEmpty() }
            .map { it.attribute.code }

        var errorCount = missingRequired.size
        if (titleState.text.length < TitleMinLength) errorCount++
        if (descriptionState.text.length < DescriptionMinLength) errorCount++
        if (s.location == null) errorCount++

        analytics.logEvent(
            AnalyticsEvents.AD_PREVIEW_ATTRIBUTES_LOADED,
            mapOf(
                "error_count" to errorCount,
                "missing_required" to missingRequired.joinToString(",").take(100),
            ),
        )
    }

    /** SIR-219: `ad_ai_pick_shown` once per preview, when the first attribute list shows AI picks. */
    private fun logAiPicksShown() {
        if (aiPicksShownLogged) return
        aiPicksShownLogged = true
        val count = currentState().aiPicks.size
        if (count > 0) {
            analytics.logEvent(AnalyticsEvents.AD_AI_PICK_SHOWN, generationParams + mapOf("count" to count))
        }
    }

    private fun reportShownError(reason: String, throwable: Throwable? = null, recordNonFatal: Boolean = true) {
        analytics.reportShownError(
            screen = AnalyticsScreenCode,
            reason = reason,
            throwable = throwable,
            recordNonFatal = recordNonFatal,
        )
    }

    private suspend fun displayAccountName(account: OlxAccountRecord?): String {
        val name = account?.profile?.name
        return if (!name.isNullOrBlank()) name else getString(Res.string.publish_target_account_fallback_name)
    }

    private fun updateAccountUiState(record: OlxAccountsRecord) {
        if (screenshotMode) {
            setState {
                it.copy(
                    targetAccount = ScreenshotPlaceholderAccount,
                    showTargetAccountRow = true,
                    accountPickerItems = emptyList(),
                )
            }
            return
        }

        val countryCode = olxCountryStore.current.code
        val accountsForCountry = record.accounts.filter { it.countryCode == countryCode }
        val activeIndex = record.activeByCountry[countryCode]
        val active = accountsForCountry.find { it.localIndex == activeIndex }
        // Active-first, matching the ordering U1 already establishes for the Profile accounts
        // list - sortedByDescending is stable, so ties keep their original relative order.
        val sorted = accountsForCountry.sortedByDescending { it.localIndex == activeIndex }

        setState {
            it.copy(
                targetAccount = active?.toPublishTargetAccount(),
                // Invisible below 2 connected accounts (PRD §3/Q20): a single-account seller must
                // see no new decision on this screen at all.
                showTargetAccountRow = accountsForCountry.size > 1,
                accountPickerItems = sorted.map { account ->
                    PublishAccountPickerItem(
                        localIndex = account.localIndex,
                        name = account.profile?.name.orEmpty(),
                        email = account.profile?.email.orEmpty(),
                        avatarUrl = account.profile?.avatarUrl,
                        isBusiness = account.profile?.isBusiness == true,
                        isActive = account.localIndex == activeIndex,
                        needsReconnect = account.state == OlxAccountState.NeedsReconnect,
                    )
                },
            )
        }
    }

    private fun OlxAccountRecord.toPublishTargetAccount() = PublishTargetAccount(
        name = profile?.name.orEmpty(),
        avatarUrl = profile?.avatarUrl,
        isBusiness = profile?.isBusiness == true,
    )

    private suspend fun regenerateDescription() {
        if (currentState().isUpdatingListing) return

        val before = listingSnapshot()
        setState { it.copy(isRegeneratingDescription = true) }
        analytics.logEvent(AnalyticsEvents.AD_DESCRIPTION_REGENERATE_STARTED, rewriteParams)
        try {
            val original = descriptionState.text.toString()
            val analysis = openAiClient.analyzeThing(
                images = advertisement.images,
                sellerPrompt = filledAdvertisement.sellerPrompt,
                country = olxCountryStore.current,
                previousResponseId = currentState().conversationResponseId?.let(::ResponseId),
            )
            // These photos already carried a listing once, so a refusal here is a regeneration that
            // did not work rather than a fresh verdict on the photos: the seller keeps the text they
            // have and can try again, instead of being sent back to re-shoot.
            val generated = when (analysis) {
                is AdAnalysis.Generated -> analysis.advertisement
                is AdAnalysis.Unusable -> {
                    analytics.logEvent(AnalyticsEvents.AD_DESCRIPTION_REGENERATE_FAILED, rewriteParams)
                    reportShownError(reason = "regenerate_photos_unusable:${analysis.reason.code}")
                    postEffect(ShowMessage(getString(Res.string.error_regenerate_description_failed)))
                    return
                }
            }
            // A new listing is what the seller asked for, so it replaces an edit made meanwhile;
            // only text added at the end, such as a dictated phrase, carries over.
            descriptionState.setTextAndPlaceCursorAtEnd(
                mergeRewrittenDescription(original, descriptionState.text.toString(), generated.description)
                    ?: generated.description
            )
            val attemptNumber = currentState().regenerationCount + 1
            val attemptId = adGenerationLogRepository.logAttempt(
                AdGenerationAttempt(
                    sessionId = generationSessionId,
                    attemptNumber = attemptNumber,
                    previousAttemptId = currentState().currentAttemptId,
                    countryCode = olxCountryStore.current.code,
                    modelId = AD_GENERATION_MODEL_ID,
                    promptVersion = AD_GENERATION_PROMPT_VERSION,
                    imagePaths = advertisement.images,
                    sellerPrompt = filledAdvertisement.sellerPrompt,
                    title = generated.title,
                    description = generated.description,
                    suggestedPrice = generated.suggestedPrice,
                    minPrice = generated.minPrice,
                    maxPrice = generated.maxPrice,
                )
            )
            // The vote belonged to the text we just replaced, so it starts over with the new one.
            setState {
                it.copy(
                    regenerationCount = attemptNumber,
                    selectedVote = null,
                    currentAttemptId = attemptId ?: it.currentAttemptId,
                    conversationResponseId = analysis.responseId.id,
                )
            }
            highlightChangesSince(before)
            analytics.logEvent(AnalyticsEvents.AD_DESCRIPTION_REGENERATE_SUCCEEDED, rewriteParams)
        } catch (error: CancellationException) {
            // Leaving the screen mid-request is not a failure and must not skew the metric.
            throw error
        } catch (error: Throwable) {
            if (error is CancellationException) throw error
            analytics.logEvent(AnalyticsEvents.AD_DESCRIPTION_REGENERATE_FAILED, rewriteParams)
            reportShownError(reason = "regenerate_failed", throwable = error)
            postEffect(ShowMessage(getString(Res.string.error_regenerate_description_failed)))
        } finally {
            setState { it.copy(isRegeneratingDescription = false) }
        }
    }

    private suspend fun polishDescription() {
        val instruction = currentState().polishInstruction.trim()
        if (instruction.isEmpty()) return
        if (currentState().isUpdatingListing) return

        val before = listingSnapshot()
        setState { it.copy(isPolishingDescription = true) }
        analytics.logEvent(AnalyticsEvents.AD_DESCRIPTION_POLISH_STARTED, rewriteParams)
        try {
            val original = descriptionState.text.toString()
            val polished = openAiClient.polishListing(
                images = currentState().images,
                title = titleState.text.toString(),
                description = original,
                currentPrices = OpenAIClient.PriceRange(
                    suggested = currentState().price,
                    min = currentState().minPrice,
                    max = currentState().maxPrice,
                ),
                instruction = instruction,
                sellerPrompt = filledAdvertisement.sellerPrompt,
                country = olxCountryStore.current,
                previousResponseId = currentState().conversationResponseId?.let(::ResponseId),
            )
            val listing = polished.advertisement
            val merged = mergeRewrittenDescription(original, descriptionState.text.toString(), listing.description)
            if (merged == null) {
                // The seller changed the text while the request ran; their edit wins, and the
                // kept instruction lets them polish again.
                analytics.logEvent(AnalyticsEvents.AD_DESCRIPTION_POLISH_FAILED, rewriteParams)
                reportShownError(reason = "polish_stale", recordNonFatal = false)
                postEffect(ShowMessage(getString(Res.string.error_polish_failed)))
                return
            }
            descriptionState.setTextAndPlaceCursorAtEnd(merged)

            // Every polish prices the listing again, a price set by hand included (owner,
            // 2026-10-27). The analytics below show whether sellers then set their own price back.
            val priceBefore = currentState().price
            priceWasHandSetBeforePolish = priceBefore.roundToLong() != aiSuggestedPrice.roundToLong()
            aiSuggestedPrice = listing.suggestedPrice
            polishedPrice = listing.suggestedPrice
            // Unlike a regeneration, the vote stays and no attempt is logged: the vote rates the
            // photo-based generation on the attempt row, which a polish leaves as it is.
            setState {
                it.copy(
                    polishInstruction = "",
                    conversationResponseId = polished.responseId.id,
                    price = listing.suggestedPrice,
                    minPrice = listing.minPrice,
                    maxPrice = listing.maxPrice,
                    priceRevision = it.priceRevision + 1,
                )
            }
            analytics.logEvent(
                AnalyticsEvents.AD_DESCRIPTION_POLISH_SUCCEEDED,
                rewriteParams + mapOf(
                    "same_item" to polished.sameItem,
                    "price_was_hand_set" to priceWasHandSetBeforePolish,
                    "price_change_pct" to percentChange(from = priceBefore, to = listing.suggestedPrice),
                ),
            )
            if (!polished.sameItem) {
                refreshForNewItem(title = listing.title, description = merged)
            }
            highlightChangesSince(before)
        } catch (error: CancellationException) {
            // Leaving the screen mid-request is not a failure and must not skew the metric.
            throw error
        } catch (error: Throwable) {
            analytics.logEvent(AnalyticsEvents.AD_DESCRIPTION_POLISH_FAILED, rewriteParams)
            reportShownError(reason = "polish_failed", throwable = error)
            postEffect(ShowMessage(getString(Res.string.error_polish_failed)))
        } finally {
            setState { it.copy(isPolishingDescription = false) }
        }
    }

    /**
     * SIR-86: the polished listing names a different item, so the title, the category and the
     * attributes follow it (owner, 2026-10-27). The attribute fill reads the polished title and
     * description with the photos. A failure here leaves the polished description and price in
     * place and says only that the category could not be found.
     */
    private suspend fun refreshForNewItem(title: String, description: String) {
        val isGuest = currentState().isGuest
        // Guests have no category, and no title suggestion stream to skip.
        if (!isGuest) skipRestoredTitleSuggestion = true
        titleState.setTextAndPlaceCursorAtEnd(title)
        if (isGuest) return

        try {
            val category = categoriesRepository.categorySuggestion(title).first()
            val attributes = categoriesRepository.getAttributes(category.id).first()
            val filled = try {
                openAiClient.fillAdditionalInfo(
                    attributes = attributes,
                    title = title,
                    description = description,
                    images = currentState().images,
                    sellerPrompt = filledAdvertisement.sellerPrompt,
                )
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                // The seller fills the attributes in by hand; the validation banner lists them.
                analytics.recordException(error, "polish_attribute_fill_failed")
                emptyMap()
            }
            val categoryLabel = categoryPath(category)
            setState {
                it.copy(
                    aiFilledAttributes = filled,
                    // The seller confirmed the other item's values, not these.
                    confirmedAiPicks = emptySet(),
                    categoryLabel = categoryLabel,
                    selectedCategory = category,
                    attributeItems = attributes.map { attribute ->
                        OlxAttributeState(attribute = attribute, selectedValues = listOfNotNull(filled[attribute.code]?.value))
                    },
                    attributesLoadState = AttributesLoadState.Loaded,
                )
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Throwable) {
            val unsupported = error is UnsupportedOlxCategoryException
            reportShownError(
                reason = if (unsupported) "polish_category_not_supported" else "polish_category_refresh_failed",
                throwable = error,
            )
            val message = if (unsupported) {
                getString(Res.string.error_category_not_supported)
            } else {
                getString(Res.string.error_category_suggestion_failed)
            }
            postEffect(ShowMessage(message))
        }
    }

    private fun listingSnapshot() = ListingSnapshot(
        title = titleState.text.toString(),
        description = descriptionState.text.toString(),
        price = currentState().price.roundToLong(),
        categoryId = currentState().selectedCategory?.id,
    )

    /** Marks the fields that differ from [before], so the screen highlights what a result changed. */
    private fun highlightChangesSince(before: ListingSnapshot) {
        val after = listingSnapshot()
        val changed = buildSet {
            if (after.title != before.title) add(ListingField.Title)
            if (after.description != before.description) add(ListingField.Description)
            if (after.price != before.price) add(ListingField.Price)
            if (after.categoryId != before.categoryId) add(ListingField.Category)
        }
        if (changed.isEmpty()) return
        setState { it.copy(changedFields = changed, changedFieldsRevision = it.changedFieldsRevision + 1) }
    }

    /**
     * A draft keeps only the category id; its name and path come from OLX's category list. With
     * no network and no list loaded yet in this session, the lookup fails: the id is kept, and the
     * details card shows its Retry, which looks the category up again before loading its details.
     * Returns false when the lookup failed.
     */
    private suspend fun restoreCategory(id: Int): Boolean {
        val category = try {
            categoriesRepository.getCategoryById(id)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            unresolvedCategoryId = id
            reportShownError(reason = "category_restore_failed", throwable = error)
            setState { it.copy(attributesLoadState = AttributesLoadState.Failed) }
            return false
        }
        unresolvedCategoryId = null
        category?.let { updateSelectedCategory(it) }
        return true
    }

    private suspend fun updateSelectedCategory(category: OlxCategory) {
        unresolvedCategoryId = null
        // The category on screen with its attributes loaded: nothing to change, and reloading would
        // drop the values the seller has already picked.
        val current = currentState()
        if (current.selectedCategory?.id == category.id && current.attributesLoadState == AttributesLoadState.Loaded) {
            return
        }
        val categoryLabel = categoryPath(category)
        setState {
            it.copy(
                categoryLabel = categoryLabel,
                selectedCategory = category,
                attributeItems = emptyList(),
                attributesLoadState = AttributesLoadState.Loading,
            )
        }
        selectedCategoryId.emit(category.id)
    }

    private suspend fun categoryPath(category: OlxCategory): String {
        val path = mutableListOf(category.label)
        var parentId = category.parentId
        while (parentId != null) {
            val parent = categoriesRepository.getCategoryById(parentId) ?: break
            path.add(0, parent.label)
            parentId = parent.parentId
        }
        return path.joinToString(" / ")
    }

    /**
     * Writes [edit] into this listing's draft. Skips the write when the draft already holds it, so
     * opening a draft does not reorder Drafts, and does nothing when there is no draft: publish
     * deletes it, and a write landing after that must not bring it back.
     *
     * `advertisement.suggestedPrice` is not touched; the seller's price goes into `sellerPrice`.
     * Attributes are merged, not replaced: a category change loads another attribute list, and the
     * values the model filled for the earlier category have to survive a reopen. The category and
     * the generation attempt are written once the preview has them, so a reopened draft keeps the
     * seller's category and credits a publish to the attempt whose text it carries.
     */
    private suspend fun persistDraft(edit: DraftEdit) {
        val stored = draftsRepository.get(generationSessionId) ?: return
        val listing = stored.listing
        val rebuilt = listing.copy(
            advertisement = listing.advertisement.copy(
                title = edit.title,
                description = edit.description,
                images = edit.state.images,
            ),
            filledAttributes = (listing.filledAttributes + edit.state.attributeValues.toMap())
                .filterValues { it.isNotEmpty() },
            sellerPrice = edit.state.price,
            selectedCategoryId = edit.state.selectedCategoryId ?: listing.selectedCategoryId,
            lastAttemptId = edit.state.attemptId ?: listing.lastAttemptId,
            conversationResponseId = edit.state.conversationResponseId ?: listing.conversationResponseId,
            aiFilledAttributes = edit.state.aiFilledAttributes,
            // This ViewModel's own record wins: a write that read the draft before
            // mintPublishExternalId stored the id must not put the draft back without it.
            publishExternalId = publishExternalId ?: listing.publishExternalId,
        )
        persistedDraftEdit = edit
        if (rebuilt.forComparison() == listing.forComparison()) return
        draftsRepository.upsert(
            stored.copy(
                listing = rebuilt,
                updatedAtEpochSeconds = Clock.System.now().toEpochMilliseconds() / 1000,
            ),
        )
    }

    /** An unset seller price is the suggestion, and an attribute with no values is no attribute. */
    private fun AdvertisementWithAttributes.forComparison() = copy(
        sellerPrice = sellerPrice ?: advertisement.suggestedPrice,
        filledAttributes = filledAttributes.filterValues { it.isNotEmpty() },
    )

    private fun readSavedState(): PreviewAdSavedState =
        savedStateHandle.get<String>(PreviewAdSavedStateKey)
            ?.let { runCatching { json.decodeFromString<PreviewAdSavedState>(it) }.getOrNull() }
            ?: PreviewAdSavedState()

    private fun toSavedState(
        state: PreviewAdState,
        title: String,
        description: String,
        successData: PublishSuccessData?,
    ): PreviewAdSavedState {
        val attributeValues = state.attributeItems
            .associate { it.attribute.code to it.selectedValues }
            .ifEmpty { readSavedState().attributeValues }
        return PreviewAdSavedState(
            title = title,
            description = description,
            price = state.price,
            selectedCategoryId = state.selectedCategory?.id ?: unresolvedCategoryId,
            attributeValues = attributeValues,
            location = state.location,
            publishSuccessData = successData,
            publishExternalId = publishExternalId,
            images = state.images,
        )
    }
}

/** What a regeneration or a polish can rewrite, compared before and after it runs. */
private data class ListingSnapshot(
    val title: String,
    val description: String,
    val price: Long,
    val categoryId: Int?,
)

private val DictationField.analyticsCode: String
    get() = when (this) {
        DictationField.Title -> "title"
        DictationField.Description -> "description"
        DictationField.PolishInstruction -> "polish_instruction"
    }

/**
 * SIR-219: the `confidence_bucket` param: `none` when the AI did not fill the attribute, else
 * `lt_50`, `50_69`, `70_89` or `90_plus` (percent).
 */
internal fun confidenceBucket(confidence: Double?): String = when {
    confidence == null -> "none"
    confidence < 0.5 -> "lt_50"
    confidence < 0.7 -> "50_69"
    confidence < 0.9 -> "70_89"
    else -> "90_plus"
}

/** Whole percent from [from] to [to]; 0 when [from] is not a price. */
internal fun percentChange(from: Float, to: Float): Int =
    if (from <= 0f) 0 else ((to - from) / from * 100f).roundToInt()

/**
 * The [rewritten] description from a polish or regeneration, with anything the seller added at
 * the end while it ran, such as a dictated phrase, kept after it. Null when [current] changed
 * anywhere else since [original] was sent.
 */
internal fun mergeRewrittenDescription(original: String, current: String, rewritten: String): String? {
    if (!current.startsWith(original)) return null
    val added = current.substring(original.length).trim()
    return if (added.isEmpty()) rewritten else appendDictatedText(rewritten, added)
}

/**
 * SIR-215: one entry per published attribute the attribute fill had filled, for
 * `ad_attribute_ai_outcome`: `attribute` (code), `confidence` (rounded to 2 decimals), `outcome`
 * (`kept`, `changed` or `emptied`), `ai_value` and `final_value` (option codes; `final_value` is
 * empty when emptied). Attributes outside the published category are not reported.
 */
internal fun aiAttributeOutcomes(
    attributeItems: List<OlxAttributeState>,
    aiFilled: Map<String, AiFilledAttribute>,
): List<Map<String, Any>> = attributeItems.mapNotNull { item ->
    val ai = aiFilled[item.attribute.code] ?: return@mapNotNull null
    val finalValue = item.selectedValues.joinToString(",") { it.code }
    mapOf(
        "attribute" to item.attribute.code,
        "confidence" to (ai.confidence * 100).roundToInt() / 100.0,
        "outcome" to when {
            item.selectedValues.isEmpty() -> "emptied"
            finalValue == ai.value.code -> "kept"
            else -> "changed"
        },
        "ai_value" to ai.value.code.take(100),
        "final_value" to finalValue.take(100),
    )
}
