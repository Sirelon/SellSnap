package com.sirelon.sellsnap.features.seller.ad.generate_ad

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelStore
import com.aallam.openai.client.OpenAI
import com.aallam.openai.client.OpenAIConfig
import com.aallam.openai.client.RetryStrategy
import com.mohamedrejeb.calf.io.KmpFile
import com.mohamedrejeb.calf.io.getPath
import com.sirelon.sellsnap.analytics.Analytics
import com.sirelon.sellsnap.analytics.AnalyticsEvents
import com.sirelon.sellsnap.features.auth.data.InMemoryOlxKeyValueStore
import com.sirelon.sellsnap.features.common.presentation.awaitEffect
import com.sirelon.sellsnap.features.media.PassthroughImageFormatConverter
import com.sirelon.sellsnap.features.media.upload.DraftMediaFileStore
import com.sirelon.sellsnap.features.media.upload.DraftPhoto
import com.sirelon.sellsnap.features.media.upload.MediaUploadHelper
import com.sirelon.sellsnap.features.media.upload.MediaUploadRepository
import com.sirelon.sellsnap.features.media.upload.PersistedDraftPhoto
import com.sirelon.sellsnap.features.media.upload.PhotoUploadStatus
import com.sirelon.sellsnap.features.media.upload.PhotoUploader
import com.sirelon.sellsnap.features.media.upload.UploadedFile
import com.sirelon.sellsnap.features.media.upload.UploadingItem
import com.sirelon.sellsnap.features.seller.ad.AdFlowTimerStore
import com.sirelon.sellsnap.features.seller.ad.Advertisement
import com.sirelon.sellsnap.features.seller.ad.AdvertisementWithAttributes
import com.sirelon.sellsnap.features.seller.ad.generation_log.NoOpAdGenerationLogRepository
import com.sirelon.sellsnap.features.seller.ad.loadScreenshotPhotos
import com.sirelon.sellsnap.features.seller.auth.data.GuestModeStore
import com.sirelon.sellsnap.features.seller.auth.data.OlxAccountRecord
import com.sirelon.sellsnap.features.seller.auth.data.OlxAccountState
import com.sirelon.sellsnap.features.seller.auth.data.OlxAccountStore
import com.sirelon.sellsnap.features.seller.auth.data.OlxAccountsRecord
import com.sirelon.sellsnap.features.seller.auth.data.OlxProfileSnapshot
import com.sirelon.sellsnap.features.seller.auth.domain.OlxTokens
import com.sirelon.sellsnap.features.seller.auth.data.OlxApiClient
import com.sirelon.sellsnap.features.seller.auth.data.OlxAuthRepository
import com.sirelon.sellsnap.features.seller.auth.data.OlxAuthSessionStore
import com.sirelon.sellsnap.features.seller.auth.data.OlxCountryStore
import com.sirelon.sellsnap.features.seller.auth.data.OlxCredentialsProvider
import com.sirelon.sellsnap.features.seller.auth.data.OlxRedirectHandler
import com.sirelon.sellsnap.features.seller.auth.data.OlxRemoteErrorParser
import com.sirelon.sellsnap.features.seller.auth.data.createOlxHttpClient
import com.sirelon.sellsnap.features.seller.auth.domain.OlxAuthCallback
import com.sirelon.sellsnap.features.seller.auth.domain.OlxCountry
import com.sirelon.sellsnap.features.seller.categories.data.CategoriesRepository
import com.sirelon.sellsnap.features.seller.categories.domain.CategoriesMapper
import com.sirelon.sellsnap.features.seller.drafts.Draft
import com.sirelon.sellsnap.features.seller.drafts.InMemoryDraftsRepository
import com.sirelon.sellsnap.features.seller.openai.OpenAIClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockEngineConfig
import io.ktor.client.engine.mock.MockRequestHandler
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import com.sirelon.sellsnap.features.common.presentation.awaitEffect
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * SIR-119: cancelling a running generation must stop it, keep the photos and prompt so a retry
 * can reuse them, and log exactly one `ad_generation_abandoned` - never a second terminal event.
 * The OpenAI call is made to hang via [awaitCancellation] so the test can cancel mid-flight
 * without racing the real 2-minute generation timeout under virtual time (see `runCurrent` below).
 *
 * SIR-121: [buildGenerationStageParams] is a pure top-level function, so its own tests below don't
 * need the ViewModel harness at all.
 */
class GenerateAdViewModelTest {

    private val testJson = Json { ignoreUnknownKeys = true; isLenient = true; explicitNulls = false }
    private val testDispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `attribute fill params are present only once a category was fetched`() {
        assertEquals(
            emptyMap(),
            attributeFillParams(attributeCount = null, attributesAsked = 0, attributesFilled = 0, fillFailed = false),
        )
        assertEquals(
            mapOf("attribute_count" to 5, "attributes_asked" to 4, "attributes_filled" to 3, "attribute_fill_failed" to false),
            attributeFillParams(attributeCount = 5, attributesAsked = 4, attributesFilled = 3, fillFailed = false),
        )
    }

    @Test
    fun `a succeeded run carries every finished stage`() {
        val params = buildGenerationStageParams(
            durationMs = 5_000L,
            photoCount = 3,
            uploadMs = 1_000L,
            uploadBytes = 2_400_000L,
            modelMs = 3_200L,
            attributesMs = 700L,
        )

        assertEquals(5_000L, params["duration_ms"])
        assertEquals(3, params["photo_count"])
        assertEquals(1_000L, params["upload_ms"])
        assertEquals(2_400_000L, params["upload_bytes"])
        assertEquals(3_200L, params["model_ms"])
        assertEquals(700L, params["attributes_ms"])
    }

    @Test
    fun `a guest run never carries attributes_ms`() {
        val params = buildGenerationStageParams(
            durationMs = 4_000L,
            photoCount = 2,
            uploadMs = 800L,
            uploadBytes = 1_600_000L,
            modelMs = 2_500L,
            attributesMs = null,
        )

        assertFalse(params.containsKey("attributes_ms"), "guest flow never fills attributes, so the param must be absent, not zero")
        assertTrue(params.containsKey("upload_ms"))
        assertTrue(params.containsKey("model_ms"))
    }

    @Test
    fun `a run that failed during upload carries only duration_ms and photo_count`() {
        val params = buildGenerationStageParams(
            durationMs = 900L,
            photoCount = 3,
            uploadMs = null,
            uploadBytes = null,
            modelMs = null,
            attributesMs = null,
        )

        assertEquals(setOf("duration_ms", "photo_count"), params.keys)
    }

    @Test
    fun `a run abandoned mid-model-call carries the finished upload stage only`() {
        val params = buildGenerationStageParams(
            durationMs = 6_000L,
            photoCount = 1,
            uploadMs = 1_200L,
            uploadBytes = 900_000L,
            modelMs = null,
            attributesMs = null,
        )

        assertEquals(setOf("duration_ms", "photo_count", "upload_ms", "upload_bytes"), params.keys)
    }

    @Test
    fun `an expired connection offers Reconnect, logs it once, and the tap opens it`() =
        runTest(testDispatcher) {
            val harness = buildHarness()
            runCurrent()
            assertEquals(null, harness.viewModel.state.value.reconnectAccountName)

            harness.accountStore.write(expiredAccountRecord(countryCode = "ua", name = "Olena"))
            runCurrent()
            assertEquals("Olena", harness.viewModel.state.value.reconnectAccountName)
            // A second write - e.g. another account's refresh - shows the same card, not a second event.
            harness.accountStore.write(expiredAccountRecord(countryCode = "ua", name = "Olena", lastUsed = 5))
            runCurrent()
            val shown = harness.analytics.events.filter { it.first == AnalyticsEvents.RECONNECT_PROMPT_SHOWN }
            assertEquals(listOf(mapOf<String, Any>("source" to "generate")), shown.map { it.second })

            harness.viewModel.onEvent(GenerateAdContract.GenerateAdEvent.ReconnectClicked)
            harness.viewModel.effects.awaitEffect<GenerateAdContract.GenerateAdEffect.OpenReconnect>()
            assertEquals(1, harness.analytics.events.count { it.first == AnalyticsEvents.RECONNECT_PROMPT_TAPPED })
        }

    @Test
    fun `an expired account in another market offers nothing here`() =
        runTest(testDispatcher) {
            val harness = buildHarness()
            harness.accountStore.write(expiredAccountRecord(countryCode = "pl", name = "Jan"))
            runCurrent()

            assertEquals(null, harness.viewModel.state.value.reconnectAccountName)
            assertTrue(harness.analytics.events.none { it.first == AnalyticsEvents.RECONNECT_PROMPT_SHOWN })
        }

    private fun expiredAccountRecord(countryCode: String, name: String, lastUsed: Long = 0) = OlxAccountsRecord(
        accounts = listOf(
            OlxAccountRecord(
                localIndex = 1,
                countryCode = countryCode,
                tokens = OlxTokens(
                    accessToken = "dead-token",
                    refreshToken = "dead-refresh-token",
                    expiresInSeconds = 86_400,
                    tokenType = "bearer",
                    scope = "v2 read write",
                    issuedAtEpochSeconds = 0,
                ),
                profile = OlxProfileSnapshot(name = name, email = null, avatarUrl = null, isBusiness = false),
                lastUsedAtEpochSeconds = lastUsed,
                lastRefreshedAtEpochSeconds = 0,
                state = OlxAccountState.NeedsReconnect,
            ),
        ),
        activeByCountry = mapOf(countryCode to 1),
        nextLocalIndex = 2,
    )

    @Test
    fun `photos and the note survive a switch to another tab and back`() =
        runTest(testDispatcher) {
            // SIR-188: a tab switch clears the back stack, so the GenerateAd entry's ViewModel and
            // SavedStateHandle are gone; the ViewModel built on return must start from the input store.
            val fileStore = InMemoryDraftMediaFileStore()
            val harness = buildHarness(draftMediaFileStore = fileStore)
            val picked = loadScreenshotPhotos()[1]
            harness.viewModel.onEvent(
                GenerateAdContract.GenerateAdEvent.UploadFilesResult(result = Result.success(listOf(picked))),
            )
            val before = harness.viewModel.state.first { it.uploads.size == 2 }
            runCurrent()

            ViewModelStore().apply { put("generate_ad", harness.viewModel) }.clear()
            val returned = harness.createViewModel().state.value

            assertEquals(before.uploads.keys.map { it.getPath() }.toSet(), returned.uploads.keys.map { it.getPath() }.toSet())
            assertEquals("Nike Air Max 90, worn twice", returned.prompt)
            assertEquals(
                "drafts/photo1.jpg",
                returned.uploads.values.firstNotNullOf { it.uploadedFile }.path,
                "an uploaded photo is not uploaded again",
            )
        }

    @Test
    fun `cancel stops the generation, keeps the photos, and logs exactly one abandoned event`() =
        runTest(testDispatcher) {
            val harness = buildHarness()
            val uploadsBeforeCancel = harness.viewModel.state.value.uploads

            harness.viewModel.onEvent(GenerateAdContract.GenerateAdEvent.Submit)
            // runCurrent(), not advanceUntilIdle(): the generation is wrapped in a 2-minute
            // withTimeoutOrNull, and advanceUntilIdle() would fast-forward virtual time straight to
            // that timeout since the hung OpenAI call is the only other pending work.
            runCurrent()

            assertTrue(harness.viewModel.state.value.isLoading, "submit must be loading before cancel can be tested")
            assertEquals(1, harness.analytics.events.count { it.first == AnalyticsEvents.AD_GENERATION_STARTED })

            harness.viewModel.onEvent(GenerateAdContract.GenerateAdEvent.Cancel)
            advanceUntilIdle()

            assertFalse(harness.viewModel.state.value.isLoading)
            assertEquals(
                uploadsBeforeCancel,
                harness.viewModel.state.value.uploads,
                "cancel must keep the photos for a retry",
            )
            assertEquals("Nike Air Max 90, worn twice", harness.viewModel.state.value.prompt)

            val abandoned = harness.analytics.events.filter { it.first == AnalyticsEvents.AD_GENERATION_ABANDONED }
            assertEquals(1, abandoned.size, "exactly one abandoned event, never a second terminal event")
            assertEquals("cancel", abandoned.single().second["trigger"])
            assertTrue(harness.analytics.events.none { it.first == AnalyticsEvents.AD_GENERATION_SUCCEEDED })
            assertTrue(harness.analytics.events.none { it.first == AnalyticsEvents.AD_GENERATION_FAILED })
        }

    @Test
    fun `a second Submit before the first starts loading does not start a second generation`() =
        runTest(testDispatcher) {
            val harness = buildHarness()

            // A double-tap dispatches both events before the first submit() coroutine has even
            // started running - isLoading only flips true inside its onStart, well after its first
            // suspension point (currentSession()). The Submit handler's synchronous isLoading guard
            // is what has to catch this, not the flow itself.
            harness.viewModel.onEvent(GenerateAdContract.GenerateAdEvent.Submit)
            harness.viewModel.onEvent(GenerateAdContract.GenerateAdEvent.Submit)
            runCurrent()

            assertEquals(
                1,
                harness.analytics.events.count { it.first == AnalyticsEvents.AD_GENERATION_STARTED },
                "a second Submit before isLoading flips true must not start a second generation",
            )

            harness.viewModel.onEvent(GenerateAdContract.GenerateAdEvent.Cancel)
            advanceUntilIdle()

            assertEquals(1, harness.analytics.events.count { it.first == AnalyticsEvents.AD_GENERATION_ABANDONED })
        }

    @Test
    fun `cancel during upload leaves the photo ready to upload again, and the retry uploads it`() =
        runTest(testDispatcher) {
            val harness = buildHarness(uploader = HangingPhotoUploader(), initialUpload = UploadingItem())

            harness.viewModel.onEvent(GenerateAdContract.GenerateAdEvent.Submit)
            runCurrent()
            assertTrue(
                harness.viewModel.state.value.uploads.values.single().isUploading,
                "the pending photo must be uploading before cancel can be tested",
            )

            harness.viewModel.onEvent(GenerateAdContract.GenerateAdEvent.Cancel)
            advanceUntilIdle()

            val afterCancel = harness.viewModel.state.value.uploads.values.single()
            assertFalse(afterCancel.isUploading, "a cancelled upload must not keep its spinner")
            assertTrue(afterCancel.isPending, "the photo is simply not uploaded yet")

            // Before the fix, the leftover isUploading flag made the retry skip this photo, so the
            // model got an empty image list and OpenAIClient's require() failed in ~10 ms.
            harness.viewModel.onEvent(GenerateAdContract.GenerateAdEvent.Submit)
            runCurrent()
            assertTrue(
                harness.viewModel.state.value.uploads.values.single().isUploading,
                "the retry must upload the photo again, not skip it",
            )
            assertEquals(0, harness.viewModel.state.value.completedSteps)
            assertTrue(harness.analytics.events.none { it.first == AnalyticsEvents.AD_GENERATION_FAILED })

            harness.viewModel.onEvent(GenerateAdContract.GenerateAdEvent.Cancel)
            advanceUntilIdle()
        }

    @Test
    fun `opening a draft reopens the preview for it and logs draft_opened`() =
        runTest(testDispatcher) {
            val harness = buildHarness()
            val saved = listing("Nike Air Max 90")
            harness.draftsRepository.upsert(draft(saved, countryCode = "ua", updatedAt = 1_000L))
            val latest = harness.viewModel.state.first { it.latestDraft != null }.latestDraft!!

            harness.viewModel.onEvent(GenerateAdContract.GenerateAdEvent.OpenDraft(latest))

            val effect = harness.viewModel.effects.awaitEffect<GenerateAdContract.GenerateAdEffect.OpenAdPreview>()
            assertEquals(saved, effect.ad)
            val opened = harness.analytics.events.single { it.first == AnalyticsEvents.DRAFT_OPENED }
            assertEquals("generate", opened.second["source"])
        }

    @Test
    fun `the drafts section shows the latest draft of the current country and follows a country change`() =
        runTest(testDispatcher) {
            val harness = buildHarness()
            harness.draftsRepository.upsert(draft(listing("Older Ukrainian listing"), countryCode = "ua", updatedAt = 1_000L))
            harness.draftsRepository.upsert(draft(listing("Latest Ukrainian listing"), countryCode = "ua", updatedAt = 2_000L))
            harness.draftsRepository.upsert(draft(listing("Polish listing"), countryCode = "pl", updatedAt = 3_000L))

            try {
                val inUkraine = harness.viewModel.state.first { it.latestDraft != null }
                assertEquals("Latest Ukrainian listing", inUkraine.latestDraft?.listing?.advertisement?.title)

                harness.countryStore.save(OlxCountry.PL)

                val inPoland = harness.viewModel.state.first { state ->
                    state.latestDraft?.listing?.advertisement?.title == "Polish listing"
                }
                assertEquals("PLN", inPoland.draftsCurrency.code)
            } finally {
                // save() writes the process-global current country, which other tests read.
                harness.countryStore.save(OlxCountry.UA)
            }
        }

    @Test
    fun `see all asks the screen to open Drafts`() = runTest(testDispatcher) {
        val harness = buildHarness()

        harness.viewModel.onEvent(GenerateAdContract.GenerateAdEvent.OpenAllDrafts)

        harness.viewModel.effects.awaitEffect<GenerateAdContract.GenerateAdEffect.OpenDrafts>()
    }

    @Test
    fun `an empty answer is retried once with the same photo urls and the second answer succeeds`() =
        runTest(testDispatcher) {
            val requestBodies = mutableListOf<String>()
            val harness = buildHarness(handler = { request ->
                requestBodies += (request.body as TextContent).text
                respondWithListing(if (requestBodies.size == 1) EMPTY_LISTING else VALID_LISTING)
            })

            harness.viewModel.onEvent(GenerateAdContract.GenerateAdEvent.Submit)
            val effect = harness.viewModel.effects.awaitEffect<GenerateAdContract.GenerateAdEffect.OpenAdPreview>()

            assertEquals(2, requestBodies.size)
            assertEquals(requestBodies[0], requestBodies[1], "the retry sends the same photo urls, nothing re-uploaded")
            assertEquals("Nike Air Max 90", effect.ad.advertisement.title)
            val succeeded = harness.analytics.events.single { it.first == AnalyticsEvents.AD_GENERATION_SUCCEEDED }
            assertEquals(1, succeeded.second["retry_count"])
            assertTrue(harness.analytics.events.none { it.first == AnalyticsEvents.AD_GENERATION_FAILED })
        }

    @Test
    fun `an answer that is fine first time logs retry_count 0`() = runTest(testDispatcher) {
        val harness = buildHarness(handler = { respondWithListing(VALID_LISTING) })

        harness.viewModel.onEvent(GenerateAdContract.GenerateAdEvent.Submit)
        harness.viewModel.effects.awaitEffect<GenerateAdContract.GenerateAdEffect.OpenAdPreview>()

        val succeeded = harness.analytics.events.single { it.first == AnalyticsEvents.AD_GENERATION_SUCCEEDED }
        assertEquals(0, succeeded.second["retry_count"])
    }

    @Test
    fun `two empty answers fail with reason empty_output after exactly one retry`() =
        runTest(testDispatcher) {
            var requests = 0
            val harness = buildHarness(handler = {
                requests++
                respondWithListing(EMPTY_LISTING)
            })

            harness.viewModel.onEvent(GenerateAdContract.GenerateAdEvent.Submit)
            harness.viewModel.effects.awaitEffect<GenerateAdContract.GenerateAdEffect.ShowMessage>()

            assertEquals(2, requests, "one try plus exactly one retry")
            val failed = harness.analytics.events.single { it.first == AnalyticsEvents.AD_GENERATION_FAILED }
            assertEquals("empty_output", failed.second["reason"])
            assertEquals(1, failed.second["retry_count"])
            assertTrue(harness.analytics.events.none { it.first == AnalyticsEvents.AD_GENERATION_SUCCEEDED })
            assertFalse(harness.viewModel.state.value.isLoading)
        }

    @Test
    fun `one failed photo upload shows one error and records one non-fatal`() =
        runTest(testDispatcher) {
            val harness = buildHarness(uploader = FailingPhotoUploader(), initialUpload = UploadingItem())

            harness.viewModel.onEvent(GenerateAdContract.GenerateAdEvent.Submit)
            advanceUntilIdle()

            val shown = harness.analytics.events.filter { it.first == AnalyticsEvents.ERROR_SHOWN }
            assertEquals(1, shown.size, "the upload failure is shown once, not again by the generation catch")
            assertEquals("photo_upload_failed", shown.single().second["reason"])
            assertEquals(1, harness.analytics.exceptions.size)
            assertEquals("upload boom", harness.analytics.exceptions.single().message)

            val failed = harness.analytics.events.single { it.first == AnalyticsEvents.AD_GENERATION_FAILED }
            assertEquals("photo_upload", failed.second["reason"])
            assertFalse(harness.viewModel.state.value.isLoading)
        }

    private fun io.ktor.client.engine.mock.MockRequestHandleScope.respondWithListing(listing: String) = respond(
        content = """{"id":"resp_1","status":"completed","output":[{"id":"msg_1","type":"message","role":"assistant","content":[{"type":"output_text","text":${Json.encodeToString(String.serializer(), listing)}}]}]}""",
        headers = headersOf(HttpHeaders.ContentType, "application/json"),
    )

    // --- test harness -----------------------------------------------------------------------

    private fun listing(title: String) = AdvertisementWithAttributes(
        advertisement = Advertisement(
            title = title,
            description = "Description of $title",
            images = listOf("https://x/$title.jpg"),
            suggestedPrice = 100f,
            minPrice = 90f,
            maxPrice = 110f,
        ),
        filledAttributes = emptyMap(),
        generationSessionId = "session-$title",
    )

    private fun draft(listing: AdvertisementWithAttributes, countryCode: String, updatedAt: Long) = Draft(
        id = checkNotNull(listing.generationSessionId),
        countryCode = countryCode,
        createdAtEpochSeconds = updatedAt,
        updatedAtEpochSeconds = updatedAt,
        listing = listing,
    )

    private suspend fun buildHarness(
        uploader: PhotoUploader = AlreadyUploadedPhotoUploader(),
        initialUpload: UploadingItem = UploadingItem(
            progress = 100.0,
            uploadedFile = UploadedFile(id = "1", path = "drafts/photo1.jpg"),
        ),
        handler: MockRequestHandler = { awaitCancellation() },
        draftMediaFileStore: DraftMediaFileStore = FakeDraftMediaFileStore,
    ): Harness {
        val analytics = FakeAnalytics()
        val engine = MockEngine(
            MockEngineConfig().apply {
                addHandler(handler)
                dispatcher = testDispatcher
            },
        )
        val guestModeStore = GuestModeStore(InMemoryOlxKeyValueStore())
        val countryStore = OlxCountryStore(InMemoryOlxKeyValueStore(), analytics).apply { save(OlxCountry.UA) }
        val errorParser = OlxRemoteErrorParser(testJson)
        val httpClient = createOlxHttpClient(engine)
        val authRepository = OlxAuthRepository(
            httpClient = httpClient,
            credentialsProvider = TestCredentialsProvider(),
            accountStore = OlxAccountStore(InMemoryOlxKeyValueStore(), testJson),
            countryStore = countryStore,
            authSessionStore = OlxAuthSessionStore(InMemoryOlxKeyValueStore(), testJson),
            redirectHandler = TestRedirectHandler(),
            guestModeStore = guestModeStore,
            errorParser = errorParser,
        )

        val olxApiClient = OlxApiClient(httpClient = httpClient, json = testJson, errorParser = errorParser)
        val categoriesRepository = CategoriesRepository(
            olxApiClient = olxApiClient,
            appApiClient = olxApiClient,
            accountStore = OlxAccountStore(InMemoryOlxKeyValueStore(), testJson),
            mapper = CategoriesMapper(),
            countryStore = countryStore,
        )
        val openAi = OpenAIClient(
            openAI = OpenAI(
                config = OpenAIConfig(token = "test-token", engine = engine, retry = RetryStrategy(maxRetries = 0)),
            ),
            json = testJson,
        )
        val mediaUploadHelper = MediaUploadHelper(
            imageFormatConverter = PassthroughImageFormatConverter(),
            repository = MediaUploadRepository(uploader = uploader),
        )

        val draftsRepository = InMemoryDraftsRepository()
        val accountStore = OlxAccountStore(InMemoryOlxKeyValueStore(), testJson)
        val adFlowTimerStore = AdFlowTimerStore()
        val inputStore = GenerateAdInputStore()
        // A fresh SavedStateHandle each time, as a new GenerateAd back-stack entry gets.
        val createViewModel = {
            GenerateAdViewModel(
                mediaUploadHelper = mediaUploadHelper,
                draftMediaFileStore = draftMediaFileStore,
                categoriesRepository = categoriesRepository,
                openAi = openAi,
                authRepository = authRepository,
                countryStore = countryStore,
                adFlowTimerStore = adFlowTimerStore,
                inputStore = inputStore,
                savedStateHandle = SavedStateHandle(),
                json = testJson,
                analytics = analytics,
                adGenerationLogRepository = NoOpAdGenerationLogRepository,
                draftsRepository = draftsRepository,
                accountStore = accountStore,
            )
        }
        val viewModel = createViewModel()

        authRepository.enterGuestMode()

        // A real bundled photo (already "uploaded"), not a bare KmpFile - see loadScreenshotPhotos
        // KDoc: KmpFile has no common constructor, so this is the only way commonTest code can
        // hand the ViewModel a real one.
        val photoFile = loadScreenshotPhotos().first()
        viewModel.setState {
            it.copy(
                prompt = "Nike Air Max 90, worn twice",
                uploads = mapOf(photoFile to initialUpload),
            )
        }

        return Harness(
            viewModel = viewModel,
            createViewModel = createViewModel,
            analytics = analytics,
            draftsRepository = draftsRepository,
            countryStore = countryStore,
            accountStore = accountStore,
        )
    }

    private companion object {
        const val EMPTY_LISTING = """{"title":"","description":"","suggestedPrice":0,"minPrice":0,"maxPrice":0}"""
        const val VALID_LISTING =
            """{"title":"Nike Air Max 90","description":"Worn twice, clean sole.","suggestedPrice":1500,"minPrice":1200,"maxPrice":1800}"""
    }

    private data class Harness(
        val viewModel: GenerateAdViewModel,
        val createViewModel: () -> GenerateAdViewModel,
        val analytics: FakeAnalytics,
        val draftsRepository: InMemoryDraftsRepository,
        val countryStore: OlxCountryStore,
        val accountStore: OlxAccountStore,
    )

    private class TestCredentialsProvider : OlxCredentialsProvider {
        override suspend fun getClientId(): String = "test-client-id"
        override suspend fun getClientSecret(): String = "test-client-secret"
    }

    private class TestRedirectHandler : OlxRedirectHandler {
        override fun buildRedirectUri(platform: com.sirelon.sellsnap.platform.PlatformTargets): String =
            "selolxai://olx-auth/callback"

        override fun parseCallback(url: String): OlxAuthCallback {
            val parsed = io.ktor.http.Url(url)
            return OlxAuthCallback(
                code = parsed.parameters["code"],
                state = parsed.parameters["state"],
                error = parsed.parameters["error"],
                errorDescription = parsed.parameters["error_description"],
            )
        }
    }

    private class FakeAnalytics : Analytics {
        val events = mutableListOf<Pair<String, Map<String, Any>>>()
        val exceptions = mutableListOf<Throwable>()
        override fun logEvent(name: String, params: Map<String, Any>) {
            events += name to params
        }
        override fun setUserId(userId: String?) {}
        override fun setUserProperty(name: String, value: String?) {}
        override fun recordException(throwable: Throwable, message: String?) {
            exceptions += throwable
        }
        override fun log(message: String) {}
        override fun setAnalyticsCollectionEnabled(enabled: Boolean) {}
        override fun setCrashlyticsCollectionEnabled(enabled: Boolean) {}
    }

    /** Keeps the picked files by path, so a photo written to the saved state can be restored. */
    private class InMemoryDraftMediaFileStore : DraftMediaFileStore {
        private val files = mutableMapOf<String, KmpFile>()

        override suspend fun persist(file: KmpFile): PersistedDraftPhoto? {
            val path = stablePath(file) ?: return null
            return PersistedDraftPhoto(file = file, photo = DraftPhoto(id = path, path = path, displayName = null))
        }

        override fun restore(photo: DraftPhoto): KmpFile? = files[photo.path]

        override fun stablePath(file: KmpFile): String? = file.getPath()?.also { files[it] = file }

        override suspend fun delete(photos: List<DraftPhoto>) {
            photos.forEach { files.remove(it.path) }
        }

        override suspend fun deleteAll() = files.clear()
    }

    private object FakeDraftMediaFileStore : DraftMediaFileStore {
        override suspend fun persist(file: KmpFile): PersistedDraftPhoto? = null
        override fun restore(photo: DraftPhoto): KmpFile? = null
        override fun stablePath(file: KmpFile): String? = null
        override suspend fun delete(photos: List<DraftPhoto>) {}
        override suspend fun deleteAll() {}
    }

    private class AlreadyUploadedPhotoUploader : PhotoUploader {
        override suspend fun publicUrl(path: String): String = "https://example.test/$path"
        override fun uploadFile(path: String, byteArray: ByteArray): Flow<PhotoUploadStatus> =
            flow { error("the test photo is already uploaded - uploadFile must not be called") }
    }

    /** An upload that never finishes, so a test can cancel while it is in flight. */
    private class HangingPhotoUploader : PhotoUploader {
        override suspend fun publicUrl(path: String): String = "https://example.test/$path"
        override fun uploadFile(path: String, byteArray: ByteArray): Flow<PhotoUploadStatus> =
            flow { awaitCancellation() }
    }

    /** An upload that fails, so a test can check what the seller is told about it. */
    private class FailingPhotoUploader : PhotoUploader {
        override suspend fun publicUrl(path: String): String = "https://example.test/$path"
        override fun uploadFile(path: String, byteArray: ByteArray): Flow<PhotoUploadStatus> =
            flow { throw IllegalStateException("upload boom") }
    }
}
