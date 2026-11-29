package com.sirelon.sellsnap.features.seller.ad.generate_ad

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.aallam.openai.api.exception.OpenAIAPIException
import com.aallam.openai.api.exception.OpenAIHttpException
import com.aallam.openai.api.exception.OpenAITimeoutException
import com.mohamedrejeb.calf.io.KmpFile
import com.mohamedrejeb.calf.io.getName
import com.mohamedrejeb.calf.io.readByteArray
import com.sirelon.sellsnap.analytics.Analytics
import com.sirelon.sellsnap.analytics.AnalyticsEvents
import com.sirelon.sellsnap.features.media.SpeechToTextError
import com.sirelon.sellsnap.features.media.analyticsCode
import com.sirelon.sellsnap.features.media.appendDictatedText
import com.sirelon.sellsnap.features.media.isDefect
import com.sirelon.sellsnap.features.media.messageRes
import com.sirelon.sellsnap.analytics.reportShownError
import com.sirelon.sellsnap.features.common.presentation.BaseViewModel
import com.sirelon.sellsnap.features.media.SharedImagesBridge
import com.sirelon.sellsnap.features.media.ui.MAX_PHOTOS
import com.sirelon.sellsnap.features.media.upload.DraftMediaFileStore
import com.sirelon.sellsnap.features.media.upload.DraftPhoto
import com.sirelon.sellsnap.features.media.upload.MediaUploadHelper
import com.sirelon.sellsnap.features.media.upload.MediaUploadUpdate
import com.sirelon.sellsnap.features.media.upload.PersistedDraftPhoto
import com.sirelon.sellsnap.features.media.upload.UploadedFile
import com.sirelon.sellsnap.features.media.upload.UploadingItem
import com.sirelon.sellsnap.features.seller.ad.AdFlowTimerStore
import com.sirelon.sellsnap.features.seller.ad.AdvertisementWithAttributes
import com.sirelon.sellsnap.features.seller.ad.data.IncompleteGeneratedAdException
import com.sirelon.sellsnap.features.seller.ad.generation_log.AdGenerationAttempt
import com.sirelon.sellsnap.features.seller.ad.generation_log.AdGenerationLogRepository
import com.sirelon.sellsnap.features.seller.auth.data.OlxAccountState
import com.sirelon.sellsnap.features.seller.auth.data.OlxAccountStore
import com.sirelon.sellsnap.features.seller.auth.data.OlxAuthRepository
import com.sirelon.sellsnap.features.seller.auth.data.OlxCountryStore
import com.sirelon.sellsnap.features.seller.auth.domain.SellerSessionMode
import com.sirelon.sellsnap.features.seller.ad.loadScreenshotPhotos
import com.sirelon.sellsnap.features.seller.ad.screenshotMode
import com.sirelon.sellsnap.features.seller.categories.data.CategoriesRepository
import com.sirelon.sellsnap.features.seller.categories.data.UnsupportedOlxCategoryException
import com.sirelon.sellsnap.features.seller.currency.domain.OlxCurrency
import com.sirelon.sellsnap.features.seller.drafts.Draft
import com.sirelon.sellsnap.features.seller.drafts.DraftsRepository
import com.sirelon.sellsnap.features.seller.openai.buildAttributeQuestions
import com.sirelon.sellsnap.features.seller.openai.AD_GENERATION_MODEL_ID
import com.sirelon.sellsnap.features.seller.openai.AD_GENERATION_PROMPT_VERSION
import com.sirelon.sellsnap.features.seller.openai.AdAnalysis
import com.sirelon.sellsnap.features.seller.openai.OpenAIClient
import com.sirelon.sellsnap.features.seller.openai.UnusablePhotoReason
import com.sirelon.sellsnap.generated.resources.Res
import com.sirelon.sellsnap.generated.resources.error_category_not_supported
import com.sirelon.sellsnap.generated.resources.error_app_check_failed
import com.sirelon.sellsnap.generated.resources.error_generate_ad_failed
import com.sirelon.sellsnap.generated.resources.error_photo_different_items
import com.sirelon.sellsnap.generated.resources.error_photo_unreadable
import com.sirelon.sellsnap.generated.resources.error_selected_files_process_failed
import com.sirelon.sellsnap.generated.resources.error_upload_file_failed
import com.sirelon.sellsnap.generated.resources.photos_limit_kept_message
import com.sirelon.sellsnap.generated.resources.publish_target_account_fallback_name
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.TimeSource
import kotlin.uuid.Uuid
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import com.sirelon.sellsnap.platform.PlatformTargets

private const val GuestProcessingStepCount = 3
private const val AuthenticatedProcessingStepCount = 5
private const val GenerateAdSavedStateKey = "generate_ad_saved_state"
private const val OpenAIRequestFailedPrefix = "OpenAI request failed:"
private const val AnalyticsScreenCode = "generate_ad"

/**
 * How long the model gets to answer before the generation is called off.
 *
 * Measured p50 is ~16s and the worst observed run was 96s, so this is roughly a 25% margin over
 * anything real. The alternative is the OpenAI client's own 5-minute request timeout, which in
 * practice means a spinner the seller force-quits out of - and a force-quit leaves no event
 * behind, so those runs were invisible in analytics too.
 */
private val AdGenerationTimeout = 2.minutes

/** Thrown instead of letting `withTimeout` raise a [kotlinx.coroutines.CancellationException],
 * which [kotlinx.coroutines.flow.catch] would pass straight through as a cancellation rather than
 * a failure the seller can be told about and retry. */
internal class AdGenerationTimeoutException : Exception("Ad generation exceeded $AdGenerationTimeout")

/** A photo upload failed during generation. [GenerateAdViewModel.handleUploadUpdate] has already shown
 * and reported it, so the generation failure path only ends the run and adds nothing for the seller. */
internal class PhotoUploadFailedException(message: String) : Exception(message)

class GenerateAdViewModel internal constructor(
    private val mediaUploadHelper: MediaUploadHelper,
    private val draftMediaFileStore: DraftMediaFileStore,
    private val categoriesRepository: CategoriesRepository,
    private val openAi: OpenAIClient,
    private val authRepository: OlxAuthRepository,
    private val countryStore: OlxCountryStore,
    private val adFlowTimerStore: AdFlowTimerStore,
    private val inputStore: GenerateAdInputStore,
    private val savedStateHandle: SavedStateHandle,
    private val json: Json,
    private val analytics: Analytics,
    private val adGenerationLogRepository: AdGenerationLogRepository,
    private val draftsRepository: DraftsRepository,
    private val accountStore: OlxAccountStore,
) : BaseViewModel<GenerateAdContract.GenerateAdState, GenerateAdContract.GenerateAdEvent, GenerateAdContract.GenerateAdEffect>() {

    private val restoredSavedState = readSavedState()

    /** The in-flight [submit] flow, so a [GenerateAdContract.GenerateAdEvent.Cancel] can stop it. */
    private var generationJob: Job? = null

    /** Set right before cancelling [generationJob] so `onCompletion` can tell a user cancel apart
     * from leaving the screen mid-generation - both cancel the same job. Null means "left". */
    private var cancelTrigger: String? = null

    init {
        state
            .drop(1)
            .map(::toSavedState)
            .distinctUntilChanged()
            .onEach { snapshot ->
                savedStateHandle[GenerateAdSavedStateKey] = json.encodeToString(snapshot)
                inputStore.savedState = snapshot
            }
            .launchIn(viewModelScope)

        if (screenshotMode) seedScreenshotPhotos()
        observeSharedImages()

        combine(draftsRepository.drafts(), countryStore.currentFlow) { all, country ->
            all.filter { it.countryCode == country.code } to OlxCurrency.fallbackFor(country)
        }
            .onEach { (drafts, currency) ->
                setState { it.copy(latestDraft = drafts.firstOrNull(), draftsCurrency = currency) }
            }
            .launchIn(viewModelScope)

        observeExpiredConnection()
    }

    /**
     * SIR-201: while the active account for the market needs a reconnect, the screen offers it.
     * Generation itself goes on as usual - the catalog reads fall back to the app's own token -
     * so the card only says what the seller must do before publishing.
     */
    private fun observeExpiredConnection() {
        var shownLogged = false
        combine(accountStore.recordFlow, countryStore.currentFlow) { record, country ->
            val activeIndex = record.activeByCountry[country.code]
            record.accounts.find { it.localIndex == activeIndex && it.state == OlxAccountState.NeedsReconnect }
        }
            .map { account ->
                account?.let { it.profile?.name?.takeIf(String::isNotBlank) ?: getString(Res.string.publish_target_account_fallback_name) }
            }
            .distinctUntilChanged()
            .onEach { name ->
                if (name != null && !shownLogged) {
                    shownLogged = true
                    analytics.logEvent(AnalyticsEvents.RECONNECT_PROMPT_SHOWN, mapOf("source" to "generate"))
                }
                setState { it.copy(reconnectAccountName = name) }
            }
            .launchIn(viewModelScope)
    }

    /**
     * Photos shared in from the OS share sheet (MainActivity.publishSharedImages) arrive on this
     * same bridge AppNavigationViewModel used to route here - consumed the same way manually
     * picked photos are.
     */
    private fun observeSharedImages() {
        SharedImagesBridge.pending
            .filterNotNull()
            .onEach { files ->
                SharedImagesBridge.consume()
                onFileResult(GenerateAdContract.GenerateAdEvent.UploadFilesResult(result = Result.success(files)))
            }
            .launchIn(viewModelScope)
    }

    /**
     * Screenshot runs cannot reliably drive the OS photo picker (see ScreenshotPhotos.kt),
     * so the bundled test photos are injected through the very same event the picker emits.
     * Skipped when photos were already restored, so a process death does not duplicate them.
     */
    private fun seedScreenshotPhotos() {
        viewModelScope.launch {
            if (currentState().uploads.isNotEmpty()) return@launch
            val files = loadScreenshotPhotos()
            if (files.isEmpty()) return@launch
            onFileResult(
                GenerateAdContract.GenerateAdEvent.UploadFilesResult(result = Result.success(files)),
            )
        }
    }

    override fun onEvent(event: GenerateAdContract.GenerateAdEvent) {
        when (event) {
            is GenerateAdContract.GenerateAdEvent.PromptChanged -> {
                setState {
                    it.copy(
                        prompt = event.value,
                        errorMessage = null,
                    )
                }
            }

            is GenerateAdContract.GenerateAdEvent.PromptDictated -> {
                setState {
                    it.copy(
                        prompt = appendDictatedText(it.prompt, event.text).take(MAX_PROMPT_CHARS),
                        errorMessage = null,
                    )
                }
                analytics.logEvent(AnalyticsEvents.AD_TEXT_DICTATED, mapOf("field" to "ai_hint"))
            }

            is GenerateAdContract.GenerateAdEvent.DictationFailed -> {
                val error = event.error
                reportShownError(reason = "dictation_${error.analyticsCode}", recordNonFatal = error.isDefect)
                // An unsupported language hides the mic instead, which says enough.
                if (error != SpeechToTextError.LanguageUnsupported) {
                    viewModelScope.launch { showError(getString(error.messageRes)) }
                }
            }

            is GenerateAdContract.GenerateAdEvent.Submit -> {
                // Synchronous, ahead of submit()'s first suspension point (currentSession()):
                // a double-tap that lands before isLoading would otherwise flip true starts a
                // second submit() that overwrites generationJob, orphaning the first one Cancel
                // was meant to reach.
                if (currentState().isLoading) return
                setState { it.copy(isLoading = true) }
                viewModelScope.launch {
                    submit()
                }
            }

            is GenerateAdContract.GenerateAdEvent.UploadFilesResult -> onFileResult(event)

            is GenerateAdContract.GenerateAdEvent.Cancel -> {
                cancelTrigger = "cancel"
                generationJob?.cancel()
            }

            is GenerateAdContract.GenerateAdEvent.OpenDraft -> {
                analytics.logEvent(AnalyticsEvents.DRAFT_OPENED, mapOf("source" to "generate"))
                // The success screen's "total time" reads AdFlowTimerStore. Restart it here so a
                // reopened draft counts from the reopen, not from whenever the first photo of an
                // unrelated listing on this screen was added (markFlowStartedIfNeeded alone would
                // keep that older mark). The listing's own timer restarts on its next Submit, as it
                // already does after any preview visit.
                adFlowTimerStore.clear()
                adFlowTimerStore.markFlowStartedIfNeeded()
                postEffect(GenerateAdContract.GenerateAdEffect.OpenAdPreview(ad = event.draft.listing))
            }

            GenerateAdContract.GenerateAdEvent.ReconnectClicked -> {
                analytics.logEvent(AnalyticsEvents.RECONNECT_PROMPT_TAPPED, mapOf("source" to "generate"))
                postEffect(GenerateAdContract.GenerateAdEffect.OpenReconnect)
            }

            GenerateAdContract.GenerateAdEvent.OpenAllDrafts ->
                postEffect(GenerateAdContract.GenerateAdEffect.OpenDrafts)

            is GenerateAdContract.GenerateAdEvent.RemovePhoto -> {
                val removedPhoto = photoForFile(event.file)
                setState { current ->
                    val updatedUploads = current.uploads - event.file
                    if (updatedUploads.isEmpty()) {
                        adFlowTimerStore.clear()
                    }
                    current.copy(uploads = updatedUploads)
                }
                removedPhoto?.let { photo ->
                    viewModelScope.launch { draftMediaFileStore.delete(listOf(photo)) }
                }
            }

        }
    }

    private suspend fun submit() {
        val isGuest = authRepository.currentSession().mode == SellerSessionMode.Guest
        val generationSessionId = Uuid.random().toString()
        var generationAttemptId: String? = null
        // Per-attempt, unlike AdFlowTimerStore, whose mark spans the whole ad flow and survives a
        // retry - so it cannot answer "how long did this generation take?", which is the number
        // the 96s outlier was only visible in by diffing event timestamps in BigQuery.
        val startedAt = TimeSource.Monotonic.markNow()
        // Every ad_generation_started needs exactly one terminal event against it. Without this
        // latch, leaving the screen mid-generation ends the flow through onCompletion having
        // logged nothing, and the attempt is indistinguishable from one that silently vanished.
        var outcomeLogged = false
        cancelTrigger = null

        // Per-stage timings for the outcome events (SIR-121). Left null when a stage never
        // finished, so a failed/abandoned run only reports the stages it actually completed.
        var photoCount = 0
        var uploadMs: Long? = null
        var uploadBytes: Long? = null
        var modelMs: Long? = null
        var attributesMs: Long? = null
        // SIR-215: how much of the category the attribute fill answered (logged-in flow only).
        var attributeCount: Int? = null
        var attributesAsked = 0
        var attributesFilled = 0
        var attributeFillFailed = false
        // 0 or 1: whether the model call was retried (see retryModelCallOnce).
        var retryCount = 0

        generationJob = flowOf(1)
            .onStart {
                adFlowTimerStore.markFlowStartedIfNeeded()
                photoCount = currentState().uploads.size
                analytics.logEvent(
                    AnalyticsEvents.AD_GENERATION_STARTED,
                    mapOf("is_guest" to isGuest, "generation_id" to generationSessionId),
                )
                setState {
                    it.copy(
                        isLoading = true,
                        isGuestMode = isGuest,
                        completedSteps = 0,
                        errorMessage = null,
                    )
                }
            }

            .map {
                val result = uploadFilesAndGetPublicUrls()
                uploadMs = result.uploadMs
                uploadBytes = result.uploadedBytes
                result.urls
            }
            .onEach { setState { it.copy(completedSteps = 1) } }

            .map { images ->
                val stageStartedAt = TimeSource.Monotonic.markNow()
                // The photos are already uploaded, so a retry sends the same URLs again.
                val analysis = retryModelCallOnce(onRetry = { retryCount = 1 }) {
                    withTimeoutOrNull(AdGenerationTimeout) {
                        openAi.analyzeThing(
                            images = images,
                            sellerPrompt = state.value.prompt,
                            country = countryStore.current,
                        )
                    } ?: throw AdGenerationTimeoutException()
                }
                modelMs = stageStartedAt.elapsedNow().inWholeMilliseconds
                images to analysis
            }

            .flatMapLatest { (images, analysis) ->
                if (analysis is AdAnalysis.Unusable) {
                    // The seller has something to fix, so the flow stops here rather than opening a
                    // preview of a listing the model never managed to write.
                    logUnusablePhotos(analysis.reason, generationSessionId, images, startedAt.elapsedNow().inWholeMilliseconds)
                    outcomeLogged = true
                    return@flatMapLatest emptyFlow()
                }

                val generatedAd = (analysis as AdAnalysis.Generated).advertisement
                setState { it.copy(completedSteps = 2) }
                generationAttemptId = adGenerationLogRepository.logAttempt(
                    AdGenerationAttempt(
                        sessionId = generationSessionId,
                        attemptNumber = 0,
                        previousAttemptId = null,
                        countryCode = countryStore.current.code,
                        modelId = AD_GENERATION_MODEL_ID,
                        promptVersion = AD_GENERATION_PROMPT_VERSION,
                        imagePaths = generatedAd.images,
                        sellerPrompt = state.value.prompt,
                        title = generatedAd.title,
                        description = generatedAd.description,
                        suggestedPrice = generatedAd.suggestedPrice,
                        minPrice = generatedAd.minPrice,
                        maxPrice = generatedAd.maxPrice,
                    )
                )

                if (isGuest) {
                    flowOf(
                        AdvertisementWithAttributes(
                            advertisement = generatedAd,
                            filledAttributes = emptyMap(),
                            sellerPrompt = state.value.prompt,
                            generationSessionId = generationSessionId,
                            lastAttemptId = generationAttemptId,
                            conversationResponseId = analysis.responseId.id,
                        )
                    ).onEach {
                        setState { it.copy(completedSteps = GuestProcessingStepCount) }
                    }
                } else {
                    val attributesStageStartedAt = TimeSource.Monotonic.markNow()
                    categoriesRepository
                        .categorySuggestion(generatedAd.title)
                        .onEach { setState { it.copy(completedSteps = 3) } }

                        .flatMapLatest { categoriesRepository.getAttributes(it.id) }
                        .onEach { setState { it.copy(completedSteps = 4) } }
                        .map { attributes ->
                            val filled = try {
                                openAi.fillAdditionalInfo(
                                    attributes = attributes,
                                    title = generatedAd.title,
                                    description = generatedAd.description,
                                    images = images,
                                    sellerPrompt = state.value.prompt,
                                )
                            } catch (error: CancellationException) {
                                throw error
                            } catch (error: Throwable) {
                                // The listing is already written, so the seller gets it and fills
                                // the attributes by hand, as after a failed fill on the preview.
                                analytics.recordException(error, "attribute_fill_failed")
                                attributeFillFailed = true
                                emptyMap()
                            }
                            attributeCount = attributes.size
                            attributesAsked = buildAttributeQuestions(attributes).size
                            attributesFilled = filled.size
                            filled
                        }
                        .onEach {
                            attributesMs = attributesStageStartedAt.elapsedNow().inWholeMilliseconds
                            setState { it.copy(completedSteps = AuthenticatedProcessingStepCount) }
                        }
                        .map {
                            AdvertisementWithAttributes(
                                advertisement = generatedAd,
                                filledAttributes = it.mapValues { (_, filled) -> listOf(filled.value) },
                                aiFilledAttributes = it,
                                sellerPrompt = state.value.prompt,
                                generationSessionId = generationSessionId,
                                lastAttemptId = generationAttemptId,
                                conversationResponseId = analysis.responseId.id,
                            )
                        }
                }
            }

            .onEach { ad ->
                adFlowTimerStore.markGenerationCompleted()
                outcomeLogged = true
                analytics.logEvent(
                    AnalyticsEvents.AD_GENERATION_SUCCEEDED,
                    buildGenerationStageParams(startedAt.elapsedNow().inWholeMilliseconds, photoCount, uploadMs, uploadBytes, modelMs, attributesMs) +
                        mapOf("retry_count" to retryCount, "is_guest" to isGuest, "generation_id" to generationSessionId) +
                        attributeFillParams(attributeCount, attributesAsked, attributesFilled, attributeFillFailed),
                )
                val nowEpochSeconds = Clock.System.now().toEpochMilliseconds() / 1000
                draftsRepository.upsert(
                    Draft(
                        id = generationSessionId,
                        countryCode = countryStore.current.code,
                        createdAtEpochSeconds = nowEpochSeconds,
                        updatedAtEpochSeconds = nowEpochSeconds,
                        listing = ad,
                    ),
                )
                clearDraft()
                postEffect(GenerateAdContract.GenerateAdEffect.OpenAdPreview(ad = ad))
            }
            .catch { error ->
                // 401 after the client already retried once with a fresh App Check token: the
                // device cannot be verified. Android only - the copy names Google Play services,
                // and iOS App Check has no remedy a seller can apply.
                val appCheckRejected = error is OpenAIAPIException && error.statusCode == 401 &&
                    PlatformTargets.isAndroid()
                val message = when {
                    error is PhotoUploadFailedException -> null
                    error is UnsupportedOlxCategoryException -> getString(Res.string.error_category_not_supported)
                    appCheckRejected -> getString(Res.string.error_app_check_failed)
                    else -> error.toGenerateAdErrorMessage(
                        defaultMessage = getString(Res.string.error_generate_ad_failed),
                    )
                }
                outcomeLogged = true
                val failureReason = error.toFailureReason()
                analytics.logEvent(
                    AnalyticsEvents.AD_GENERATION_FAILED,
                    buildGenerationStageParams(startedAt.elapsedNow().inWholeMilliseconds, photoCount, uploadMs, uploadBytes, modelMs, attributesMs) +
                        mapOf("reason" to failureReason, "retry_count" to retryCount, "is_guest" to isGuest, "generation_id" to generationSessionId),
                )
                setState { it.copy(isLoading = false) }
                if (message != null) {
                    reportShownError(reason = "generation_failed:$failureReason", throwable = error)
                    showError(message)
                }
            }
            .onCompletion {
                if (!outcomeLogged) {
                    // The seller left the screen, or the process is going down, while the
                    // generation was still running. `completed_steps` says how far it got: 0 photos
                    // still uploading, 1 uploading done, 2 model answered.
                    analytics.logEvent(
                        AnalyticsEvents.AD_GENERATION_ABANDONED,
                        buildGenerationStageParams(startedAt.elapsedNow().inWholeMilliseconds, photoCount, uploadMs, uploadBytes, modelMs, attributesMs) +
                            mapOf(
                                "completed_steps" to currentState().completedSteps,
                                "trigger" to (cancelTrigger ?: "left"),
                                "generation_id" to generationSessionId,
                            ),
                    )
                }
                // Cancelling mid-upload cancels the upload coroutines, but the photos they were
                // uploading still carry isUploading = true, so they sat on the grid with a spinner
                // forever and the next submit skipped them. Those photos are just not uploaded yet.
                setState { current ->
                    current.copy(
                        isLoading = false,
                        uploads = current.uploads.mapValues { (_, item) ->
                            if (item.isUploading && item.uploadedFile == null) {
                                item.copy(isUploading = false, progress = 0.0)
                            } else {
                                item
                            }
                        },
                    )
                }
            }
            .launchIn(viewModelScope)
    }

    private data class UploadResult(val urls: List<String>, val uploadedBytes: Long, val uploadMs: Long)

    private suspend fun uploadFilesAndGetPublicUrls(): UploadResult {
        val uploads = currentState().uploads
        // Anything without an uploaded file goes up now, including a photo still flagged as
        // uploading: uploads only ever run inside a submit, and the isLoading guard allows one
        // submit at a time, so such a flag can only be left over from a cancelled attempt. Skipping
        // those photos sent the model an empty image list, and the generation failed in ~10 ms.
        val pendingFiles = uploads
            .filter { (_, item) -> item.uploadedFile == null && item.error == null }
            .keys.toList()
        val uploadedByFile = uploads
            .mapNotNull { (file, item) -> item.uploadedFile?.let { file to it } }
            .toMap()

        // Read after any format conversion (prepareFiles/onFileResult already ran), so this is the
        // byte count actually handed to the upload - not the original picked file's size. Read
        // before the timer starts, so this pass doesn't inflate upload_ms - the actual network
        // upload below reads each file again regardless.
        val uploadedBytes = pendingFiles.sumOf { it.readByteArray().size.toLong() }

        val stageStartedAt = TimeSource.Monotonic.markNow()
        val newlyUploadedByFile = if (pendingFiles.isEmpty()) {
            emptyMap()
        } else {
            mediaUploadHelper
                .uploadPreparedFiles(pendingFiles)
                .onEach(::handleUploadUpdate)
                .mapNotNull { update ->
                    when (update) {
                        is MediaUploadUpdate.Success -> update.file to update.uploadedFile
                        is MediaUploadUpdate.Failure -> throw PhotoUploadFailedException(update.message)
                        is MediaUploadUpdate.Error -> throw PhotoUploadFailedException(update.message)
                        else -> null
                    }
                }
                .toList()
                .toMap()
        }
        val uploadMs = stageStartedAt.elapsedNow().inWholeMilliseconds

        val urls = uploads.keys.mapNotNull { file ->
            (newlyUploadedByFile[file] ?: uploadedByFile[file])?.toPublicUrl()
        }
        return UploadResult(urls = urls, uploadedBytes = uploadedBytes, uploadMs = uploadMs)
    }

    private suspend fun UploadedFile.toPublicUrl(): String = mediaUploadHelper.publicUrl(path)

    /**
     * Caps the running total at [MAX_PHOTOS], not just this one batch.
     *
     * The gallery picker's own `maxItems` (see `GenerateAdScreen`) only bounds a single pick - it
     * has no way to know how many photos are already on the grid, so a seller who already has
     * photos and then picks a fresh batch could otherwise land above the cap. Files dropped here
     * were already written to disk by [draftMediaFileStore], so they are deleted rather than left
     * orphaned.
     */
    private fun onFileResult(event: GenerateAdContract.GenerateAdEvent.UploadFilesResult) {
        viewModelScope.launch {
            mediaUploadHelper
                // Screenshot-mode photos are bundled resources with a known-supported format
                // (see ScreenshotPhotos.kt), so the format check — and the Calf Android-context
                // requirement it carries — is skipped for them. Unaffected when screenshotMode
                // is false: validateFormat then evaluates to true, i.e. the prior behavior.
                .prepareFiles(selectionResult = event.result, validateFormat = !screenshotMode)
                .mapCatching { files -> files.mapNotNull { draftMediaFileStore.persist(it) } }
                .onSuccess { persistedFiles ->
                    val existingCount = currentState().uploads.size
                    if (persistedFiles.isNotEmpty() && existingCount == 0) {
                        adFlowTimerStore.markFlowStartedIfNeeded()
                    }
                    val newFiles = persistedFiles.filter { !currentState().uploads.containsKey(it.file) }
                    val (kept, dropped) = splitAtPhotoLimit(newFiles, existingCount, MAX_PHOTOS)
                    setState { current ->
                        current.copy(uploads = current.uploads + kept.associate { it.file to UploadingItem() })
                    }
                    if (dropped.isNotEmpty()) {
                        draftMediaFileStore.delete(dropped.map { it.photo })
                        reportShownError(reason = "photo_limit_reached", recordNonFatal = false)
                        postEffect(
                            GenerateAdContract.GenerateAdEffect.ShowMessage(
                                getString(Res.string.photos_limit_kept_message, MAX_PHOTOS)
                            )
                        )
                    }
                }
                .onFailure { error ->
                    reportShownError(reason = "photos_process_failed", throwable = error)
                    showError(getString(Res.string.error_selected_files_process_failed))
                }
        }
    }

    private suspend fun handleUploadUpdate(update: MediaUploadUpdate) {
        when (update) {
            MediaUploadUpdate.Started -> {
                setState { it.copy(errorMessage = null) }
            }

            is MediaUploadUpdate.AddPlaceholder -> {
                addUploadPlaceholder(update.file)
            }

            is MediaUploadUpdate.UploadStarted -> {
                updateUpload(file = update.file) { item ->
                    item.copy(isUploading = true)
                }
            }

            is MediaUploadUpdate.Progress -> {
                updateUpload(file = update.file) { item ->
                    item.copy(progress = update.progress)
                }
            }

            is MediaUploadUpdate.Success -> {
                updateUpload(file = update.file) { item ->
                    item.copy(
                        isUploading = false,
                        progress = 100.0,
                        uploadedFile = update.uploadedFile,
                    )
                }
            }

            is MediaUploadUpdate.Failure -> {
                reportShownError(reason = "photo_upload_failed", throwable = update.cause)
                handleUploadFailure(file = update.file, message = getString(Res.string.error_upload_file_failed))
            }

            is MediaUploadUpdate.Error -> {
                reportShownError(reason = "photo_upload_error")
                showError(getString(Res.string.error_upload_file_failed))
            }
        }
    }

    private fun addUploadPlaceholder(file: KmpFile) {
        setState { current ->
            if (current.uploads.containsKey(file)) {
                current
            } else {
                current.copy(
                    uploads = current.uploads + (file to UploadingItem())
                )
            }
        }
    }

    private fun handleUploadFailure(file: KmpFile, message: String) {
        val failedPhoto = photoForFile(file)
        setState { current ->
            val updatedUploads = current.uploads - file
            if (updatedUploads.isEmpty()) {
                adFlowTimerStore.clear()
            }
            current.copy(
                errorMessage = message,
                uploads = updatedUploads,
            )
        }
        failedPhoto?.let { photo ->
            viewModelScope.launch { draftMediaFileStore.delete(listOf(photo)) }
        }
        postEffect(GenerateAdContract.GenerateAdEffect.ShowMessage(message))
    }

    /**
     * The model read the photos and declined to write a listing. That is an outcome the seller can
     * act on, not a breakage, so it carries its own event and never counts as a generation failure.
     * The attempt is still recorded - reason set, copy empty - so refusals stay measurable next to
     * the attempts that did produce a listing.
     */
    private suspend fun logUnusablePhotos(
        reason: UnusablePhotoReason,
        generationSessionId: String,
        images: List<String>,
        durationMs: Long,
    ) {
        adGenerationLogRepository.logAttempt(
            AdGenerationAttempt(
                sessionId = generationSessionId,
                attemptNumber = 0,
                previousAttemptId = null,
                countryCode = countryStore.current.code,
                modelId = AD_GENERATION_MODEL_ID,
                promptVersion = AD_GENERATION_PROMPT_VERSION,
                imagePaths = images,
                sellerPrompt = state.value.prompt,
                title = "",
                description = "",
                suggestedPrice = 0f,
                minPrice = 0f,
                maxPrice = 0f,
                unrecognized = reason.code,
            )
        )
        analytics.logEvent(
            AnalyticsEvents.AD_GENERATION_PHOTOS_UNUSABLE,
            mapOf("reason" to reason.code, "duration_ms" to durationMs, "generation_id" to generationSessionId),
        )
        reportShownError(reason = "photos_unusable:${reason.code}")
        showError(getString(reason.messageRes))
    }

    private fun reportShownError(reason: String, throwable: Throwable? = null, recordNonFatal: Boolean = true) {
        analytics.reportShownError(
            screen = AnalyticsScreenCode,
            reason = reason,
            throwable = throwable,
            recordNonFatal = recordNonFatal,
        )
    }

    private fun showError(message: String) {
        setState { it.copy(errorMessage = message) }
        postEffect(GenerateAdContract.GenerateAdEffect.ShowMessage(message))
    }

    private fun Throwable.toGenerateAdErrorMessage(defaultMessage: String): String =
        message
            ?.trim()
            ?.takeIf { it.startsWith(OpenAIRequestFailedPrefix) }
            ?.removePrefix(OpenAIRequestFailedPrefix)
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: defaultMessage

    private fun Throwable.toFailureReason(): String = when {
        this is UnsupportedOlxCategoryException -> "unsupported_category"
        this is PhotoUploadFailedException -> "photo_upload"
        this is IncompleteGeneratedAdException -> if (isEmptyOutput) "empty_output" else "incomplete_ad"
        this is AdGenerationTimeoutException || this is OpenAITimeoutException -> "timeout"
        message?.startsWith(OpenAIRequestFailedPrefix) == true -> "openai_error"
        // 401 from the proxy is a missing or rejected App Check token.
        this is OpenAIAPIException -> "http_$statusCode"
        isRetryableModelFailure() || this is OpenAIHttpException -> "network"
        else -> "other:${this::class.simpleName}"
    }

    private fun updateUpload(
        file: KmpFile,
        reducer: (UploadingItem) -> UploadingItem,
    ) {
        setState { current ->
            val existing = current.uploads[file] ?: return@setState current
            current.copy(
                uploads = current.uploads + (file to reducer(existing))
            )
        }
    }

    override fun initialState(): GenerateAdContract.GenerateAdState {
        val uploads = restoredSavedState.photos.mapNotNull { photo ->
            val file = draftMediaFileStore.restore(photo) ?: return@mapNotNull null
            file to UploadingItem(
                progress = if (photo.uploadedPath != null) 100.0 else 0.0,
                uploadedFile = photo.uploadedPath?.let { UploadedFile(id = photo.uploadedId, path = it) },
            )
        }.toMap()
        return GenerateAdContract.GenerateAdState(
            prompt = restoredSavedState.prompt,
            uploads = uploads,
            showGuestConnectHint = authRepository.consumeGuestConnectHint(),
        )
    }

    private fun readSavedState(): GenerateAdSavedState =
        savedStateHandle.get<String>(GenerateAdSavedStateKey)
            ?.let { runCatching { json.decodeFromString<GenerateAdSavedState>(it) }.getOrNull() }
            ?: inputStore.savedState
            ?: GenerateAdSavedState()

    private fun toSavedState(state: GenerateAdContract.GenerateAdState): GenerateAdSavedState {
        val existingByPath = readSavedState().photos.associateBy { it.path }
        val photos = state.uploads.mapNotNull { (file, item) ->
            val path = draftMediaFileStore.stablePath(file) ?: return@mapNotNull null
            val existing = existingByPath[path]
            DraftPhoto(
                id = existing?.id ?: path,
                path = path,
                displayName = existing?.displayName ?: file.getName(),
                uploadedId = item.uploadedFile?.id ?: existing?.uploadedId,
                uploadedPath = item.uploadedFile?.path ?: existing?.uploadedPath,
            )
        }
        return GenerateAdSavedState(prompt = state.prompt, photos = photos)
    }

    private fun clearDraft() {
        val photos = readSavedState().photos
        viewModelScope.launch { draftMediaFileStore.delete(photos) }
        // Cleared here, not left to the snapshot collector: the screen may leave before it runs.
        inputStore.clear()
        // The Drafts section belongs to the repository, not to the photos and prompt being
        // cleared: resetting it here would blank the section until the repository emits again.
        setState {
            GenerateAdContract.GenerateAdState(
                latestDraft = it.latestDraft,
                draftsCurrency = it.draftsCurrency,
            )
        }
    }

    private fun photoForFile(file: KmpFile): DraftPhoto? {
        val path = draftMediaFileStore.stablePath(file) ?: return null
        return readSavedState().photos.firstOrNull { it.path == path }
    }
}

/**
 * Per-stage timings for `ad_generation_succeeded`, `ad_generation_failed` and
 * `ad_generation_abandoned` (SIR-121). `upload_ms`/`upload_bytes`, `model_ms` and `attributes_ms`
 * are only present once their stage actually finished, so a failed or abandoned run reports
 * exactly as far as it got rather than a zero or a guess.
 */
internal fun buildGenerationStageParams(
    durationMs: Long,
    photoCount: Int,
    uploadMs: Long?,
    uploadBytes: Long?,
    modelMs: Long?,
    attributesMs: Long?,
): Map<String, Any> = buildMap {
    put("duration_ms", durationMs)
    put("photo_count", photoCount)
    uploadMs?.let { put("upload_ms", it) }
    uploadBytes?.let { put("upload_bytes", it) }
    modelMs?.let { put("model_ms", it) }
    attributesMs?.let { put("attributes_ms", it) }
}

/**
 * SIR-215: `attribute_count`, `attributes_asked`, `attributes_filled` and `attribute_fill_failed`
 * for `ad_generation_succeeded`, once the category's attributes were fetched; empty for a guest
 * run, which has no category.
 */
internal fun attributeFillParams(
    attributeCount: Int?,
    attributesAsked: Int,
    attributesFilled: Int,
    fillFailed: Boolean,
): Map<String, Any> =
    if (attributeCount == null) {
        emptyMap()
    } else {
        mapOf(
            "attribute_count" to attributeCount,
            "attributes_asked" to attributesAsked,
            "attributes_filled" to attributesFilled,
            "attribute_fill_failed" to fillFailed,
        )
    }

/**
 * Splits a freshly persisted batch into what still fits under [max] given [existingCount] photos
 * already on the grid, and what has to be dropped. Pure so the running-total cap (see
 * [GenerateAdViewModel.onFileResult]) is testable without the ViewModel's upload machinery.
 */
internal fun splitAtPhotoLimit(
    newFiles: List<PersistedDraftPhoto>,
    existingCount: Int,
    max: Int,
): Pair<List<PersistedDraftPhoto>, List<PersistedDraftPhoto>> {
    val remainingSlots = (max - existingCount).coerceAtLeast(0)
    return newFiles.take(remainingSlots) to newFiles.drop(remainingSlots)
}

/**
 * Blur, darkness and an empty frame are one state to the seller - the photo did not work, take
 * another - so they share a message. The codes stay separate in the generation log, where telling
 * them apart is what would justify ever splitting the copy again.
 */
private val UnusablePhotoReason.messageRes: StringResource
    get() = when (this) {
        UnusablePhotoReason.TooBlurry,
        UnusablePhotoReason.TooDark,
        UnusablePhotoReason.NotAnItem,
        -> Res.string.error_photo_unreadable

        UnusablePhotoReason.DifferentItems -> Res.string.error_photo_different_items
    }
