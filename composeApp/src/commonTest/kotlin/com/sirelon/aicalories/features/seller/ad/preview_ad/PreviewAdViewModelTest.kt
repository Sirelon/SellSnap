package com.sirelon.sellsnap.features.seller.ad.preview_ad

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.text.TextRange
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelStore
import com.sirelon.sellsnap.analytics.Analytics
import com.sirelon.sellsnap.analytics.AnalyticsEvents
import com.sirelon.sellsnap.analytics.ShownErrorException
import com.sirelon.sellsnap.features.auth.data.InMemoryOlxKeyValueStore
import com.sirelon.sellsnap.features.common.presentation.awaitEffect
import com.sirelon.sellsnap.features.media.upload.DraftMediaFileStore
import com.sirelon.sellsnap.features.media.upload.DraftPhoto
import com.sirelon.sellsnap.features.media.upload.PersistedDraftPhoto
import com.mohamedrejeb.calf.io.KmpFile
import com.sirelon.sellsnap.features.review.ReviewPromptCoordinator
import com.sirelon.sellsnap.features.review.ReviewPromptStore
import com.sirelon.sellsnap.features.seller.ad.Advertisement
import com.sirelon.sellsnap.features.seller.ad.AiFilledAttribute
import com.sirelon.sellsnap.features.seller.ad.AdFlowTimerStore
import com.sirelon.sellsnap.features.seller.ad.AdvertisementWithAttributes
import com.sirelon.sellsnap.features.seller.ad.generate_ad.GenerateAdInputStore
import com.sirelon.sellsnap.features.seller.ad.generation_log.NoOpAdGenerationLogRepository
import com.sirelon.sellsnap.features.seller.ad.preview_ad.PreviewAdContract.AttributesLoadState
import com.sirelon.sellsnap.features.seller.ad.preview_ad.PreviewAdContract.PreviewAdEffect
import com.sirelon.sellsnap.features.seller.ad.preview_ad.PreviewAdContract.PreviewAdEvent
import com.sirelon.sellsnap.features.seller.auth.data.GuestModeStore
import com.sirelon.sellsnap.features.seller.auth.data.OlxAccountRecord
import com.sirelon.sellsnap.features.seller.auth.data.OlxAccountState
import com.sirelon.sellsnap.features.seller.auth.data.OlxAccountStore
import com.sirelon.sellsnap.features.seller.auth.data.OlxAccountsRecord
import com.sirelon.sellsnap.features.seller.auth.data.OlxApiClient
import com.sirelon.sellsnap.features.seller.auth.data.OlxAuthRepository
import com.sirelon.sellsnap.features.seller.auth.data.OlxAuthSessionStore
import com.sirelon.sellsnap.features.seller.auth.data.OlxCountryStore
import com.sirelon.sellsnap.features.seller.auth.data.OlxCredentialsProvider
import com.sirelon.sellsnap.features.seller.auth.data.OlxProfileSnapshot
import com.sirelon.sellsnap.features.seller.auth.data.OlxRedirectHandler
import com.sirelon.sellsnap.features.seller.auth.data.OlxRemoteErrorParser
import com.sirelon.sellsnap.features.seller.auth.data.createOlxAuthorizedHttpClient
import com.sirelon.sellsnap.features.seller.auth.data.createOlxHttpClient
import com.sirelon.sellsnap.features.seller.auth.domain.OlxApiError
import com.sirelon.sellsnap.features.seller.auth.domain.OlxApiException
import com.sirelon.sellsnap.features.seller.auth.domain.OlxAuthCallback
import com.sirelon.sellsnap.features.seller.auth.domain.OlxCountry
import com.sirelon.sellsnap.features.seller.auth.domain.OlxTokens
import com.sirelon.sellsnap.features.seller.categories.data.CategoriesRepository
import com.sirelon.sellsnap.features.seller.categories.domain.AttributeValidator
import com.sirelon.sellsnap.features.seller.categories.domain.CategoriesMapper
import com.sirelon.sellsnap.features.seller.categories.domain.OlxCategory
import com.sirelon.sellsnap.features.seller.currency.data.CurrencyRepository
import com.sirelon.sellsnap.features.seller.categories.domain.OlxAttributeValue
import com.sirelon.sellsnap.features.seller.drafts.Draft
import com.sirelon.sellsnap.features.seller.drafts.InMemoryDraftsRepository
import com.sirelon.sellsnap.features.seller.location.FakeLocationProvider
import com.sirelon.sellsnap.features.seller.location.OlxLocation
import com.sirelon.sellsnap.features.seller.location.data.LocationRepository
import com.sirelon.sellsnap.features.seller.openai.OpenAIClient
import com.aallam.openai.client.OpenAI
import com.aallam.openai.client.OpenAIConfig
import com.aallam.openai.client.RetryStrategy
import com.sirelon.sellsnap.features.seller.location.data.LocationStore
import com.sirelon.sellsnap.features.seller.my_ads.data.AdvertOutcomeStore
import com.sirelon.sellsnap.features.seller.profile.data.SellerAccountRepository
import com.sirelon.sellsnap.startup.AnalyticsConsentRepository
import com.sirelon.sellsnap.startup.AnalyticsConsentStore
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockEngineConfig
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import kotlinx.coroutines.flow.first
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.io.IOException

private const val TestSessionId = "test-session"

// Old enough that a rewrite of the seeded draft, which stamps the current time, is visible.
private const val SeededDraftEpochSeconds = 1_000L

// One required attribute, the shape OLX returns for a category that needs `state`.
private const val STATE_ATTRIBUTE_JSON = """{"data":[
    {"code":"state","label":"Стан","unit":"","validation":{"type":"attribute","required":true,"numeric":false,"min":null,"max":null,"allow_multiple_values":false},"values":[{"code":"used","label":"Вживане"}]}
]}"""

/**
 * SIR-83 D6/A5: the identity assertion before publish is the primary defence against publishing
 * a listing to the wrong OLX account (PRD G4 - "must be zero in the wild"). Everything here -
 * the ViewModel's viewModelScope coroutines and the mock HTTP engine's dispatch - is pinned to
 * the same [StandardTestDispatcher], matching MyAdvertsViewModelTest's pattern, so an id mismatch
 * or a switch mid-flight can be asserted deterministically rather than raced.
 */
class PreviewAdViewModelTest {

    private val testJson = Json { ignoreUnknownKeys = true; isLenient = true; explicitNulls = false }
    private val testDispatcher = StandardTestDispatcher()
    private val testCategory = OlxCategory(id = 1, label = "Electronics", parentId = null, isLeaf = true)
    private val testLocation = OlxLocation(cityId = 1, cityName = "Kyiv", districtId = null, districtName = null)

    // The draft is keyed by the listing's generationSessionId. Without one the ViewModel mints a
    // random id of its own, and a test about the draft would pass without touching it.
    private val testListing = AdvertisementWithAttributes(
        advertisement = Advertisement(
            title = "A perfectly fine test title",
            description = "A sufficiently long test description with more than thirty characters in it.",
            images = emptyList(),
            suggestedPrice = 100f,
            minPrice = 50f,
            maxPrice = 200f,
        ),
        filledAttributes = emptyMap(),
        generationSessionId = TestSessionId,
    )

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `publish aborts before POST when the fetched user id does not match the active account`() = runTest(testDispatcher) {
        val accountStore = OlxAccountStore(InMemoryOlxKeyValueStore(), testJson)
        accountStore.write(
            OlxAccountsRecord(
                accounts = listOf(account(localIndex = 1, olxUserId = 100L, accessToken = "token-a")),
                activeByCountry = mapOf("ua" to 1),
                nextLocalIndex = 2,
            ),
        )
        var postAdvertRequests = 0
        val engine = buildEngine {
            addHandler { request ->
                when {
                    request.url.encodedPath.contains("users/me") ->
                        respond(userJson(id = 999L, name = "Wrong User"), status = HttpStatusCode.OK, headers = jsonHeaders())

                    request.url.encodedPath.contains("adverts") && request.method == HttpMethod.Post -> {
                        postAdvertRequests += 1
                        respond(postAdvertJson(id = 1L), status = HttpStatusCode.OK, headers = jsonHeaders())
                    }

                    else -> respond("{}", status = HttpStatusCode.OK, headers = jsonHeaders())
                }
            }
        }
        val harness = harness(engine, accountStore)
        val viewModel = buildViewModel(harness)
        viewModel.setState { it.copy(selectedCategory = testCategory, location = testLocation, attributesLoadState = AttributesLoadState.Loaded) }
        val effects = mutableListOf<PreviewAdEffect>()
        backgroundScope.launch { viewModel.effects.collect { effects += it } }

        viewModel.onEvent(PreviewAdEvent.Publish)
        advanceUntilIdle()

        assertEquals(0, postAdvertRequests, "an id mismatch must abort before any POST adverts request")
        assertTrue(harness.analytics.events.any { it.first == AnalyticsEvents.PUBLISH_ACCOUNT_MISMATCH_ABORTED })
        assertTrue(effects.any { it is PreviewAdEffect.PublishAccountMismatch })
    }

    @Test
    fun `publish does not abort when the active account has no olxUserId yet`() = runTest(testDispatcher) {
        val accountStore = OlxAccountStore(InMemoryOlxKeyValueStore(), testJson)
        accountStore.write(
            OlxAccountsRecord(
                // The migrated legacy account, before its first successful users/me (TRD F5/D6).
                accounts = listOf(account(localIndex = 1, olxUserId = null, accessToken = "token-a", profile = null)),
                activeByCountry = mapOf("ua" to 1),
                nextLocalIndex = 2,
            ),
        )
        var postAdvertRequests = 0
        val engine = buildEngine {
            addHandler { request ->
                when {
                    request.url.encodedPath.contains("users/me") ->
                        respond(userJson(id = 555L, name = "Legacy Seller"), status = HttpStatusCode.OK, headers = jsonHeaders())

                    request.url.encodedPath.contains("adverts") && request.method == HttpMethod.Post -> {
                        postAdvertRequests += 1
                        respond(postAdvertJson(id = 2L), status = HttpStatusCode.OK, headers = jsonHeaders())
                    }

                    else -> respond("{}", status = HttpStatusCode.OK, headers = jsonHeaders())
                }
            }
        }
        val harness = harness(engine, accountStore)
        val viewModel = buildViewModel(harness)
        viewModel.setState { it.copy(selectedCategory = testCategory, location = testLocation, attributesLoadState = AttributesLoadState.Loaded) }
        val effects = mutableListOf<PreviewAdEffect>()
        backgroundScope.launch { viewModel.effects.collect { effects += it } }

        viewModel.onEvent(PreviewAdEvent.Publish)
        advanceUntilIdle()

        assertEquals(1, postAdvertRequests, "a null olxUserId (not-yet-identified legacy account) must not abort")
        assertFalse(harness.analytics.events.any { it.first == AnalyticsEvents.PUBLISH_ACCOUNT_MISMATCH_ABORTED })
        val success = effects.filterIsInstance<PreviewAdEffect.PublishSuccess>().single()
        assertEquals("Legacy Seller", success.data.accountName)
        val startedEvent = harness.analytics.events.single { it.first == AnalyticsEvents.AD_PUBLISH_STARTED }
        assertEquals(1, startedEvent.second["account_index"])
    }

    @Test
    fun `two Publish events in a row post one advert, not two`() = runTest(testDispatcher) {
        val accountStore = OlxAccountStore(InMemoryOlxKeyValueStore(), testJson)
        accountStore.write(
            OlxAccountsRecord(
                accounts = listOf(account(localIndex = 1, olxUserId = 100L, accessToken = "token-a")),
                activeByCountry = mapOf("ua" to 1),
                nextLocalIndex = 2,
            ),
        )
        var postAdvertRequests = 0
        val engine = buildEngine {
            addHandler { request ->
                when {
                    request.url.encodedPath.contains("users/me") ->
                        respond(userJson(id = 100L, name = "Seller"), status = HttpStatusCode.OK, headers = jsonHeaders())

                    request.url.encodedPath.contains("adverts") && request.method == HttpMethod.Post -> {
                        postAdvertRequests += 1
                        respond(postAdvertJson(id = 7L), status = HttpStatusCode.OK, headers = jsonHeaders())
                    }

                    else -> respond("{}", status = HttpStatusCode.OK, headers = jsonHeaders())
                }
            }
        }
        val harness = harness(engine, accountStore)
        val viewModel = buildViewModel(harness)
        viewModel.setState { it.copy(selectedCategory = testCategory, location = testLocation, attributesLoadState = AttributesLoadState.Loaded) }
        val effects = mutableListOf<PreviewAdEffect>()
        backgroundScope.launch { viewModel.effects.collect { effects += it } }

        // The seller double-taps Confirm: the sheet is still hit-testable through its dismiss
        // animation, so both taps reach the ViewModel before the first publish has suspended once.
        viewModel.onEvent(PreviewAdEvent.Publish)
        viewModel.onEvent(PreviewAdEvent.Publish)
        advanceUntilIdle()

        assertEquals(1, postAdvertRequests, "OLX has no idempotency key - a second POST is a second live listing")
        assertEquals(1, effects.filterIsInstance<PreviewAdEffect.PublishSuccess>().size)
        assertEquals(
            1,
            harness.reviewPromptStore.publishCount(),
            "the store-review gate counts live listings, so a deduplicated double-tap must count once",
        )
    }
    @Test
    fun `copying a listing counts once however often it is copied and asks only after the feedback`() =
        runTest(testDispatcher) {
            val accountStore = OlxAccountStore(InMemoryOlxKeyValueStore(), testJson)
            val harness = harness(buildEngine { addHandler { respond("{}", HttpStatusCode.OK, jsonHeaders()) } }, accountStore)
            repeat(4) { harness.reviewPromptStore.incrementCopiedListingCount() }
            harness.reviewPromptCoordinator.isReturningSession = true
            val viewModel = buildViewModel(harness)
            viewModel.onEvent(PreviewAdEvent.ListingCopied)
            viewModel.onEvent(PreviewAdEvent.ListingCopied)
            advanceUntilIdle()
            assertEquals(5, harness.reviewPromptStore.copiedListingCount())
            // error_shown: the harness's category suggestion fails, unrelated to the review ask.
            val reviewEvents = {
                harness.analytics.events.map { it.first }.filter { it != AnalyticsEvents.ERROR_SHOWN }
            }
            assertTrue(reviewEvents().isEmpty(), "no ask at the tap")

            viewModel.onEvent(PreviewAdEvent.CopyFeedbackFinished)
            viewModel.onEvent(PreviewAdEvent.CopyFeedbackFinished)
            advanceUntilIdle()
            viewModel.effects.awaitEffect<PreviewAdEffect.RequestStoreReview>()
            // The second finish is not decided again: a repeat would log a cooldown skip.
            assertEquals(listOf(AnalyticsEvents.REVIEW_PROMPT_REQUESTED), reviewEvents())
        }

    @Test
    fun `publish refuses to POST while the category's attributes have not loaded`() = runTest(testDispatcher) {
        val accountStore = OlxAccountStore(InMemoryOlxKeyValueStore(), testJson)
        accountStore.write(
            OlxAccountsRecord(
                accounts = listOf(account(localIndex = 1, olxUserId = 100L, accessToken = "token-a")),
                activeByCountry = mapOf("ua" to 1),
                nextLocalIndex = 2,
            ),
        )
        var postAdvertRequests = 0
        val engine = buildEngine {
            addHandler { request ->
                when {
                    request.url.encodedPath.contains("users/me") ->
                        respond(userJson(id = 100L, name = "Seller One"), status = HttpStatusCode.OK, headers = jsonHeaders())

                    request.url.encodedPath.contains("adverts") && request.method == HttpMethod.Post -> {
                        postAdvertRequests += 1
                        respond(postAdvertJson(id = 4L), status = HttpStatusCode.OK, headers = jsonHeaders())
                    }

                    else -> respond("{}", status = HttpStatusCode.OK, headers = jsonHeaders())
                }
            }
        }
        val harness = harness(engine, accountStore)
        val viewModel = buildViewModel(harness)
        // A category is chosen but its attributes never arrived, so `attributeItems` is empty and
        // every per-attribute check passes vacuously. OLX would reject the advert for a required
        // attribute (`state`, `size`) the seller was never shown, which is what happened in the
        // wild on 2026-09-02 - so nothing may be posted from this state.
        viewModel.setState {
            it.copy(
                selectedCategory = testCategory,
                location = testLocation,
                attributesLoadState = AttributesLoadState.Failed,
            )
        }
        viewModel.onEvent(PreviewAdEvent.Publish)
        advanceUntilIdle()

        assertEquals(0, postAdvertRequests, "attributes that never loaded must not reach POST adverts")
        assertFalse(
            harness.analytics.events.any { it.first == AnalyticsEvents.AD_PUBLISH_STARTED },
            "a publish that never leaves the client must not be counted as started",
        )
    }

    @Test
    fun `a rejected publish reports which OLX field was rejected, not just that it failed`() = runTest(testDispatcher) {
        val accountStore = OlxAccountStore(InMemoryOlxKeyValueStore(), testJson)
        accountStore.write(
            OlxAccountsRecord(
                accounts = listOf(account(localIndex = 1, olxUserId = 100L, accessToken = "token-a")),
                activeByCountry = mapOf("ua" to 1),
                nextLocalIndex = 2,
            ),
        )
        val engine = buildEngine {
            addHandler { request ->
                when {
                    request.url.encodedPath.contains("users/me") ->
                        respond(userJson(id = 100L, name = "Seller One"), status = HttpStatusCode.OK, headers = jsonHeaders())

                    // The rejection that failed 7 consecutive publishes for one seller on
                    // 2026-09-02: OLX enforces `state` at post time while its own categories API
                    // reports that attribute as optional, so AttributeValidator passes it and
                    // PostAdvertRequestMapper drops it as empty. Nothing client-side blocks the
                    // request, which is exactly why the failure has to name the field - without
                    // it, this is indistinguishable from a dropped connection.
                    request.url.encodedPath.contains("adverts") && request.method == HttpMethod.Post ->
                        respond(
                            """{"error":{"status":400,"validation":[{"field":"params.state","detail":"W tej kategorii pojawilo sie nowe pole obowiazkowe."}]}}""",
                            status = HttpStatusCode.BadRequest,
                            headers = jsonHeaders(),
                        )

                    else -> respond("{}", status = HttpStatusCode.OK, headers = jsonHeaders())
                }
            }
        }
        val harness = harness(engine, accountStore)
        val viewModel = buildViewModel(harness)
        viewModel.setState { it.copy(selectedCategory = testCategory, location = testLocation, attributesLoadState = AttributesLoadState.Loaded) }
        val effects = mutableListOf<PreviewAdEffect>()
        backgroundScope.launch { viewModel.effects.collect { effects += it } }

        viewModel.onEvent(PreviewAdEvent.Publish)
        advanceUntilIdle()

        val failed = harness.analytics.events.single { it.first == AnalyticsEvents.AD_PUBLISH_FAILED }
        assertEquals("validation:params.state", failed.second["reason"])
        assertEquals(1, failed.second["account_index"])
        assertTrue(effects.any { it is PreviewAdEffect.PublishFailure })
        assertTrue(
            harness.reviewPromptCoordinator.hadPublishErrorThisSession,
            "a seller shown a publish error is not asked to rate the app later in the same session",
        )
        assertEquals(0, harness.reviewPromptStore.publishCount())
    }

    @Test
    fun `publish without a district in a city with districts opens the district step instead of posting`() =
        runTest(testDispatcher) {
            val accountStore = OlxAccountStore(InMemoryOlxKeyValueStore(), testJson)
            accountStore.write(
                OlxAccountsRecord(
                    accounts = listOf(account(localIndex = 1, olxUserId = 100L, accessToken = "token-a")),
                    activeByCountry = mapOf("ua" to 1),
                    nextLocalIndex = 2,
                ),
            )
            var postAdvertRequests = 0
            val engine = buildEngine {
                addHandler { request ->
                    when {
                        request.url.encodedPath.endsWith("cities/1/districts") ->
                            respond(
                                """{"data":[{"id":1,"city_id":1,"name":"Holosiivskyi","latitude":50.35,"longitude":30.51}]}""",
                                status = HttpStatusCode.OK,
                                headers = jsonHeaders(),
                            )

                        request.url.encodedPath.contains("users/me") ->
                            respond(userJson(id = 100L, name = "Seller One"), status = HttpStatusCode.OK, headers = jsonHeaders())

                        request.url.encodedPath.contains("adverts") && request.method == HttpMethod.Post -> {
                            postAdvertRequests++
                            respond(postAdvertJson(id = 1L), status = HttpStatusCode.OK, headers = jsonHeaders())
                        }

                        else -> respond("{}", status = HttpStatusCode.OK, headers = jsonHeaders())
                    }
                }
            }
            val harness = harness(engine, accountStore)
            val viewModel = buildViewModel(harness)
            viewModel.setState { it.copy(selectedCategory = testCategory, location = testLocation, attributesLoadState = AttributesLoadState.Loaded) }
            val effects = mutableListOf<PreviewAdEffect>()
            backgroundScope.launch { viewModel.effects.collect { effects += it } }

            viewModel.onEvent(PreviewAdEvent.Publish)
            advanceUntilIdle()

            assertEquals(0, postAdvertRequests, "OLX rejects an advert in a city with districts that has none")
            assertTrue(effects.contains(PreviewAdEffect.PickDistrict(testLocation)))
            assertTrue(effects.none { it is PreviewAdEffect.PublishFailure })
            assertFalse(viewModel.state.value.isPublishing)
        }

    @Test
    fun `an OLX district_id rejection opens the district step, not the generic failure`() = runTest(testDispatcher) {
        val accountStore = OlxAccountStore(InMemoryOlxKeyValueStore(), testJson)
        accountStore.write(
            OlxAccountsRecord(
                accounts = listOf(account(localIndex = 1, olxUserId = 100L, accessToken = "token-a")),
                activeByCountry = mapOf("ua" to 1),
                nextLocalIndex = 2,
            ),
        )
        val engine = buildEngine {
            addHandler { request ->
                when {
                    request.url.encodedPath.contains("users/me") ->
                        respond(userJson(id = 100L, name = "Seller One"), status = HttpStatusCode.OK, headers = jsonHeaders())

                    request.url.encodedPath.contains("adverts") && request.method == HttpMethod.Post ->
                        respond(
                            """{"error":{"status":400,"validation":[{"field":"district_id","detail":"Invalid district."}]}}""",
                            status = HttpStatusCode.BadRequest,
                            headers = jsonHeaders(),
                        )

                    // The districts lookup before the POST finds none, so the POST goes out.
                    else -> respond("""{"data":[]}""", status = HttpStatusCode.OK, headers = jsonHeaders())
                }
            }
        }
        val harness = harness(engine, accountStore)
        val viewModel = buildViewModel(harness)
        viewModel.setState { it.copy(selectedCategory = testCategory, location = testLocation, attributesLoadState = AttributesLoadState.Loaded) }
        val effects = mutableListOf<PreviewAdEffect>()
        backgroundScope.launch { viewModel.effects.collect { effects += it } }

        viewModel.onEvent(PreviewAdEvent.Publish)
        advanceUntilIdle()

        assertTrue(effects.contains(PreviewAdEffect.PickDistrict(testLocation)))
        assertTrue(effects.none { it is PreviewAdEffect.PublishFailure })
        val failed = harness.analytics.events.single { it.first == AnalyticsEvents.AD_PUBLISH_FAILED }
        assertEquals("validation:district_id", failed.second["reason"])
        // SIR-155: the seller was shown this, so it is reported loudly - once.
        // The harness's title also gets a category suggestion OLX cannot answer, which is shown
        // and reported on its own; only the publish's report is under test here.
        val shown = harness.analytics.events.single {
            it.first == AnalyticsEvents.ERROR_SHOWN && it.second["reason"] != "category_not_supported"
        }
        assertEquals(mapOf("screen" to "preview_ad", "reason" to "validation:district_id"), shown.second)
        val recorded = harness.analytics.exceptions.filterIsInstance<OlxApiException>().single()
        assertEquals("district_id", (recorded.error as OlxApiError.ValidationError).field)
    }

    @Test
    fun `a too-short title is reported as shown but records no non-fatal`() = runTest(testDispatcher) {
        val engine = buildEngine {
            addHandler { respond("{}", status = HttpStatusCode.OK, headers = jsonHeaders()) }
        }
        val harness = harness(engine, OlxAccountStore(InMemoryOlxKeyValueStore(), testJson))
        val viewModel = buildViewModel(harness)
        viewModel.titleState.setTextAndPlaceCursorAtEnd("Short")

        viewModel.onEvent(PreviewAdEvent.Publish)
        viewModel.effects.awaitEffect<PreviewAdEffect.ShowMessage>()

        val shown = harness.analytics.events.single {
            it.first == AnalyticsEvents.ERROR_SHOWN && it.second["reason"] == "title_too_short"
        }
        assertEquals("preview_ad", shown.second["screen"])
        assertTrue(harness.analytics.exceptions.none { it is ShownErrorException })
    }

    @Test
    fun `publish aborts when the active account switches mid-flight even though the fetched id still matches the original target`() =
        runTest(testDispatcher) {
            val accountStore = OlxAccountStore(InMemoryOlxKeyValueStore(), testJson)
            accountStore.write(
                OlxAccountsRecord(
                    accounts = listOf(
                        account(localIndex = 1, olxUserId = 100L, accessToken = "token-a"),
                        account(localIndex = 2, olxUserId = 200L, accessToken = "token-b"),
                    ),
                    activeByCountry = mapOf("ua" to 1),
                    nextLocalIndex = 3,
                ),
            )
            var postAdvertRequests = 0
            lateinit var harness: TestHarness
            val engine = buildEngine {
                addHandler { request ->
                    when {
                        request.url.encodedPath.contains("users/me") -> {
                            // Simulate the seller switching accounts elsewhere while this
                            // publish's users/me call is already in flight (TRD "in-flight
                            // switch discard") - the id below still matches the ORIGINAL
                            // target, so only the switchEpoch check catches this.
                            harness.repository.setActiveAccount("ua", 2)
                            respond(userJson(id = 100L, name = "Seller One"), status = HttpStatusCode.OK, headers = jsonHeaders())
                        }

                        request.url.encodedPath.contains("adverts") && request.method == HttpMethod.Post -> {
                            postAdvertRequests += 1
                            respond(postAdvertJson(id = 3L), status = HttpStatusCode.OK, headers = jsonHeaders())
                        }

                        else -> respond("{}", status = HttpStatusCode.OK, headers = jsonHeaders())
                    }
                }
            }
            harness = harness(engine, accountStore)
            val viewModel = buildViewModel(harness)
            viewModel.setState { it.copy(selectedCategory = testCategory, location = testLocation, attributesLoadState = AttributesLoadState.Loaded) }
            val effects = mutableListOf<PreviewAdEffect>()
            backgroundScope.launch { viewModel.effects.collect { effects += it } }

            viewModel.onEvent(PreviewAdEvent.Publish)
            advanceUntilIdle()

            assertEquals(0, postAdvertRequests, "a switch mid-flight must abort even if the id happens to still match")
            assertTrue(harness.analytics.events.any { it.first == AnalyticsEvents.PUBLISH_ACCOUNT_MISMATCH_ABORTED })
            assertTrue(effects.any { it is PreviewAdEffect.PublishAccountMismatch })
        }

    @Test
    fun `publish surfaces a distinct reconnect effect, not the generic failure, when the account token is dead`() = runTest(testDispatcher) {
        val accountStore = OlxAccountStore(InMemoryOlxKeyValueStore(), testJson)
        accountStore.write(
            OlxAccountsRecord(
                accounts = listOf(
                    account(
                        localIndex = 1,
                        olxUserId = 100L,
                        accessToken = "token-a",
                        profile = OlxProfileSnapshot(name = "Seller One", email = "one@example.com", avatarUrl = null, isBusiness = false),
                    ),
                ),
                activeByCountry = mapOf("ua" to 1),
                nextLocalIndex = 2,
            ),
        )
        val engine = buildEngine {
            addHandler { request ->
                when {
                    request.url.encodedPath.contains("users/me") -> respond(
                        """{"error":"invalid_grant","error_description":"refresh token expired"}""",
                        status = HttpStatusCode.BadRequest,
                        headers = jsonHeaders(),
                    )

                    else -> respond("{}", status = HttpStatusCode.OK, headers = jsonHeaders())
                }
            }
        }
        val harness = harness(engine, accountStore)
        val viewModel = buildViewModel(harness)
        viewModel.setState { it.copy(selectedCategory = testCategory, location = testLocation, attributesLoadState = AttributesLoadState.Loaded) }
        viewModel.onEvent(PreviewAdEvent.Publish)

        // Awaited rather than collected-then-`advanceUntilIdle()`: the failure path resolves its
        // message through compose-resources `getString`, which hops off the test dispatcher, so
        // draining the virtual scheduler does not guarantee the effect has been posted yet. The
        // effects channel is buffered, so awaiting it cannot miss an already-sent one.
        // Awaited rather than drained with `advanceUntilIdle()`: the message is resolved through
        // compose-resources `getString`, which hops off the test dispatcher. No `withTimeout` -
        // inside `runTest` that runs on virtual time and fires the moment the scheduler idles;
        // `runTest`'s own real-time watchdog is what fails this test if nothing arrives.
        //
        // Waits for whichever of the two publish outcomes lands first, so the assertion covers
        // both halves at once - a dead token must produce the named reconnect action, and must
        // not fall through to the generic failure - while tolerating unrelated effects on the way.
        val outcome = viewModel.effects.first {
            it is PreviewAdEffect.PublishNeedsReconnect || it is PreviewAdEffect.PublishFailure
        }
        // The other tests in this file still drain-then-assert on effects, which is the trap
        // `awaitEffect` exists for - see AwaitEffect.kt. They pass today because their effects
        // carry no compose-resources text; adding any would make them flaky.

        val reconnect = assertIs<PreviewAdEffect.PublishNeedsReconnect>(outcome)
        assertTrue(reconnect.message.contains("Seller One"))
        assertTrue(reconnect.actionLabel.contains("Seller One"))
    }

    @Test
    fun `a POST that dies in transport after OLX took the advert reports success, not failure`() = runTest(testDispatcher) {
        val accountStore = OlxAccountStore(InMemoryOlxKeyValueStore(), testJson)
        accountStore.write(
            OlxAccountsRecord(
                accounts = listOf(account(localIndex = 1, olxUserId = 100L, accessToken = "token-a")),
                activeByCountry = mapOf("ua" to 1),
                nextLocalIndex = 2,
            ),
        )
        var postAdvertRequests = 0
        var lookupExternalId: String? = null
        val engine = buildEngine {
            addHandler { request ->
                val externalId = request.url.parameters["external_id"]
                when {
                    request.url.encodedPath.contains("users/me") ->
                        respond(userJson(id = 100L, name = "Seller"), status = HttpStatusCode.OK, headers = jsonHeaders())

                    externalId != null -> {
                        lookupExternalId = externalId
                        respond(advertsListJson(id = 7L), status = HttpStatusCode.OK, headers = jsonHeaders())
                    }

                    request.url.encodedPath.contains("adverts") && request.method == HttpMethod.Post -> {
                        postAdvertRequests += 1
                        // What five iOS 3.0 sellers hit: the connection dropped 14-46s into the
                        // POST, long after OLX had the advert. Nothing comes back to read.
                        throw IllegalStateException("NSURLErrorNetworkConnectionLost")
                    }

                    else -> respond("{}", status = HttpStatusCode.OK, headers = jsonHeaders())
                }
            }
        }
        val harness = harness(engine, accountStore)
        val viewModel = buildViewModel(harness)
        viewModel.setState { it.copy(selectedCategory = testCategory, location = testLocation, attributesLoadState = AttributesLoadState.Loaded) }
        val effects = mutableListOf<PreviewAdEffect>()
        backgroundScope.launch { viewModel.effects.collect { effects += it } }

        viewModel.onEvent(PreviewAdEvent.Publish)
        advanceUntilIdle()

        assertEquals(1, postAdvertRequests)
        assertTrue(lookupExternalId != null, "a lost response must be reconciled against OLX, not assumed to be a failure")
        val success = effects.filterIsInstance<PreviewAdEffect.PublishSuccess>().singleOrNull()
        assertTrue(success != null, "the advert is live on OLX, so telling the seller it failed is what makes them republish")
        assertTrue(
            effects.filterIsInstance<PreviewAdEffect.PublishFailure>().isEmpty(),
            "one publish cannot be both a success and a failure",
        )
        assertTrue(
            harness.analytics.events.any { it.first == AnalyticsEvents.AD_PUBLISH_RECONCILED },
            "the recovery has to be countable - it is the only signal that the duplicate bug is being prevented",
        )
    }

    @Test
    fun `publishing again after an attempt whose outcome was never seen asks OLX before it posts`() = runTest(testDispatcher) {
        val accountStore = OlxAccountStore(InMemoryOlxKeyValueStore(), testJson)
        accountStore.write(
            OlxAccountsRecord(
                accounts = listOf(account(localIndex = 1, olxUserId = 100L, accessToken = "token-a")),
                activeByCountry = mapOf("ua" to 1),
                nextLocalIndex = 2,
            ),
        )
        var postAdvertRequests = 0
        val engine = buildEngine {
            addHandler { request ->
                when {
                    request.url.encodedPath.contains("users/me") ->
                        respond(userJson(id = 100L, name = "Seller"), status = HttpStatusCode.OK, headers = jsonHeaders())

                    request.url.parameters["external_id"] == "attempt-that-was-cut-off" ->
                        respond(advertsListJson(id = 7L), status = HttpStatusCode.OK, headers = jsonHeaders())

                    request.url.encodedPath.contains("adverts") && request.method == HttpMethod.Post -> {
                        postAdvertRequests += 1
                        respond(postAdvertJson(id = 8L), status = HttpStatusCode.OK, headers = jsonHeaders())
                    }

                    else -> respond("{}", status = HttpStatusCode.OK, headers = jsonHeaders())
                }
            }
        }
        val harness = harness(engine, accountStore)
        // The process died mid-publish. All that survives is the saved state the ViewModel wrote
        // before the POST - the key is file-private to PreviewAdViewModel, so it is spelled out
        // here. Without `publishExternalId` this draft is indistinguishable from an untouched one.
        val restored = SavedStateHandle(
            mapOf(
                "preview_ad_saved_state" to
                    """{"title":"A perfectly fine test title","publishExternalId":"attempt-that-was-cut-off"}""",
            ),
        )
        val viewModel = buildViewModel(harness, restored)
        viewModel.setState { it.copy(selectedCategory = testCategory, location = testLocation, attributesLoadState = AttributesLoadState.Loaded) }
        val effects = mutableListOf<PreviewAdEffect>()
        backgroundScope.launch { viewModel.effects.collect { effects += it } }

        viewModel.onEvent(PreviewAdEvent.Publish)
        advanceUntilIdle()

        assertEquals(0, postAdvertRequests, "the advert from the cut-off attempt is already live - posting again lists it twice")
        assertEquals(1, effects.filterIsInstance<PreviewAdEffect.PublishSuccess>().size)
    }

    @Test
    fun `a publish OLX rejected is not second-guessed with a lookup`() = runTest(testDispatcher) {
        val accountStore = OlxAccountStore(InMemoryOlxKeyValueStore(), testJson)
        accountStore.write(
            OlxAccountsRecord(
                accounts = listOf(account(localIndex = 1, olxUserId = 100L, accessToken = "token-a")),
                activeByCountry = mapOf("ua" to 1),
                nextLocalIndex = 2,
            ),
        )
        var lookups = 0
        val engine = buildEngine {
            addHandler { request ->
                when {
                    request.url.encodedPath.contains("users/me") ->
                        respond(userJson(id = 100L, name = "Seller"), status = HttpStatusCode.OK, headers = jsonHeaders())

                    request.url.parameters["external_id"] != null -> {
                        lookups += 1
                        respond(emptyAdvertsListJson(), status = HttpStatusCode.OK, headers = jsonHeaders())
                    }

                    request.url.encodedPath.contains("adverts") && request.method == HttpMethod.Post ->
                        respond(
                            """{"error":{"status":400,"validation":[{"field":"title","title":"Title is too short"}]}}""",
                            status = HttpStatusCode.BadRequest,
                            headers = jsonHeaders(),
                        )

                    else -> respond("{}", status = HttpStatusCode.OK, headers = jsonHeaders())
                }
            }
        }
        val harness = harness(engine, accountStore)
        val viewModel = buildViewModel(harness)
        viewModel.setState { it.copy(selectedCategory = testCategory, location = testLocation, attributesLoadState = AttributesLoadState.Loaded) }
        val effects = mutableListOf<PreviewAdEffect>()
        backgroundScope.launch { viewModel.effects.collect { effects += it } }

        viewModel.onEvent(PreviewAdEvent.Publish)
        advanceUntilIdle()

        assertEquals(0, lookups, "OLX already answered that it refused the advert - asking again only burns the rate-limit budget")
        assertEquals(1, effects.filterIsInstance<PreviewAdEffect.PublishFailure>().size)
    }

    @Test
    fun `the POST carries the external_id the reconciliation later looks up`() = runTest(testDispatcher) {
        val accountStore = OlxAccountStore(InMemoryOlxKeyValueStore(), testJson)
        accountStore.write(
            OlxAccountsRecord(
                accounts = listOf(account(localIndex = 1, olxUserId = 100L, accessToken = "token-a")),
                activeByCountry = mapOf("ua" to 1),
                nextLocalIndex = 2,
            ),
        )
        var postedBody: String? = null
        val engine = buildEngine {
            addHandler { request ->
                when {
                    request.url.encodedPath.contains("users/me") ->
                        respond(userJson(id = 100L, name = "Seller"), status = HttpStatusCode.OK, headers = jsonHeaders())

                    request.url.encodedPath.contains("adverts") && request.method == HttpMethod.Post -> {
                        postedBody = (request.body as io.ktor.http.content.TextContent).text
                        respond(postAdvertJson(id = 7L), status = HttpStatusCode.OK, headers = jsonHeaders())
                    }

                    else -> respond("{}", status = HttpStatusCode.OK, headers = jsonHeaders())
                }
            }
        }
        val harness = harness(engine, accountStore)
        val savedStateHandle = SavedStateHandle()
        val viewModel = buildViewModel(harness, savedStateHandle)
        viewModel.setState { it.copy(selectedCategory = testCategory, location = testLocation, attributesLoadState = AttributesLoadState.Loaded) }

        viewModel.onEvent(PreviewAdEvent.Publish)
        advanceUntilIdle()

        val body = postedBody
        assertTrue(body != null && body.contains("external_id"), "without external_id on the POST there is nothing to reconcile against")
        // Persisted before the POST rather than after it: an id that only reaches disk once a
        // response comes back is exactly the id a mid-POST process death loses.
        val persisted = savedStateHandle.get<String>("preview_ad_saved_state")
        assertTrue(
            persisted != null && persisted.contains("publishExternalId"),
            "the id has to outlive the process for a restored draft to know a POST already went out",
        )
    }

    @Test
    fun `a landed publish carries the advert's status bucket`() = runTest(testDispatcher) {
        val accountStore = OlxAccountStore(InMemoryOlxKeyValueStore(), testJson)
        accountStore.write(
            OlxAccountsRecord(
                accounts = listOf(account(localIndex = 1, olxUserId = 100L, accessToken = "token-a")),
                activeByCountry = mapOf("ua" to 1),
                nextLocalIndex = 2,
            ),
        )
        val engine = buildEngine {
            addHandler { request ->
                when {
                    request.url.encodedPath.contains("users/me") ->
                        respond(userJson(id = 100L, name = "Seller"), status = HttpStatusCode.OK, headers = jsonHeaders())

                    request.url.encodedPath.contains("adverts") && request.method == HttpMethod.Post -> {
                        // The advert this app's own eleven-status limit blocks buyers from seeing
                        // (developer.olx.ua "Advert statuses") - the exact case SIR-118 exists to
                        // tell apart from a clean publish.
                        respond(
                            """{"data":{"id":9,"status":"limited","url":"https://www.olx.ua/d/obyavlenie/test-ID9.html"}}""",
                            status = HttpStatusCode.OK,
                            headers = jsonHeaders(),
                        )
                    }

                    else -> respond("{}", status = HttpStatusCode.OK, headers = jsonHeaders())
                }
            }
        }
        val harness = harness(engine, accountStore)
        val viewModel = buildViewModel(harness)
        viewModel.setState { it.copy(selectedCategory = testCategory, location = testLocation, attributesLoadState = AttributesLoadState.Loaded) }

        viewModel.onEvent(PreviewAdEvent.Publish)
        advanceUntilIdle()

        val succeeded = harness.analytics.events.single { it.first == AnalyticsEvents.AD_PUBLISH_SUCCEEDED }
        assertEquals("limited", succeeded.second["status"])
    }

    @Test
    fun `attributes finishing load logs error_count and missing_required for a logged-in preview`() = runTest(testDispatcher) {
        val accountStore = OlxAccountStore(InMemoryOlxKeyValueStore(), testJson)
        accountStore.write(
            OlxAccountsRecord(
                accounts = listOf(account(localIndex = 1, olxUserId = 100L, accessToken = "token-a")),
                activeByCountry = mapOf("ua" to 1),
                nextLocalIndex = 2,
            ),
        )
        val engine = buildEngine {
            addHandler { request ->
                when {
                    request.url.encodedPath.contains("attributes") ->
                        // One required attribute the seller (and the AI) left empty, one optional
                        // one - the exact "the preview asks for a field the AI leaves empty" case
                        // SIR-118 exists to surface.
                        respond(
                            """{"data":[
                                {"code":"state","label":"Стан","unit":"","validation":{"type":"attribute","required":true,"numeric":false,"min":null,"max":null,"allow_multiple_values":false},"values":[{"code":"used","label":"Вживане"}]},
                                {"code":"color","label":"Колір","unit":"","validation":{"type":"attribute","required":false,"numeric":false,"min":null,"max":null,"allow_multiple_values":false},"values":[]}
                            ]}""",
                            status = HttpStatusCode.OK,
                            headers = jsonHeaders(),
                        )

                    else -> respond("{}", status = HttpStatusCode.OK, headers = jsonHeaders())
                }
            }
        }
        val harness = harness(engine, accountStore)
        val viewModel = buildViewModel(harness)
        viewModel.setState { it.copy(location = testLocation) }
        advanceUntilIdle()

        viewModel.onEvent(PreviewAdEvent.CategorySelected(testCategory))
        advanceUntilIdle()

        val event = harness.analytics.events.single { it.first == AnalyticsEvents.AD_PREVIEW_ATTRIBUTES_LOADED }
        assertEquals(1, event.second["error_count"], "the required `state` attribute was never filled in")
        assertEquals("state", event.second["missing_required"])
    }

    @Test
    fun `attributes reloading after a category switch does not log the event a second time`() = runTest(testDispatcher) {
        val accountStore = OlxAccountStore(InMemoryOlxKeyValueStore(), testJson)
        accountStore.write(
            OlxAccountsRecord(
                accounts = listOf(account(localIndex = 1, olxUserId = 100L, accessToken = "token-a")),
                activeByCountry = mapOf("ua" to 1),
                nextLocalIndex = 2,
            ),
        )
        val otherCategory = OlxCategory(id = 2, label = "Furniture", parentId = null, isLeaf = true)
        val engine = buildEngine {
            addHandler { request ->
                when {
                    request.url.encodedPath.contains("attributes") ->
                        respond("""{"data":[]}""", status = HttpStatusCode.OK, headers = jsonHeaders())

                    else -> respond("{}", status = HttpStatusCode.OK, headers = jsonHeaders())
                }
            }
        }
        val harness = harness(engine, accountStore)
        val viewModel = buildViewModel(harness)
        viewModel.setState { it.copy(location = testLocation) }
        advanceUntilIdle()

        viewModel.onEvent(PreviewAdEvent.CategorySelected(testCategory))
        advanceUntilIdle()
        viewModel.onEvent(PreviewAdEvent.CategorySelected(otherCategory))
        advanceUntilIdle()

        assertEquals(
            1,
            harness.analytics.events.count { it.first == AnalyticsEvents.AD_PREVIEW_ATTRIBUTES_LOADED },
            "one preview screen is one seller, so switching categories must not double-count them",
        )
    }

    @Test
    fun `picking the category already shown keeps its attributes loaded`() = runTest(testDispatcher) {
        var attributeRequests = 0
        val engine = buildEngine {
            addHandler { request ->
                when {
                    request.url.encodedPath.contains("attributes") -> {
                        attributeRequests += 1
                        respond(STATE_ATTRIBUTE_JSON, status = HttpStatusCode.OK, headers = jsonHeaders())
                    }

                    else -> respond("{}", status = HttpStatusCode.OK, headers = jsonHeaders())
                }
            }
        }
        val harness = harness(engine, loggedInAccountStore())
        val viewModel = buildViewModel(harness)
        advanceUntilIdle()

        viewModel.onEvent(PreviewAdEvent.CategorySelected(testCategory))
        advanceUntilIdle()
        // The same category again, as a repeated OLX suggestion for the title delivers it. It
        // used to clear the attributes and never fetch them again: the preview showed no details
        // and "Не вдалося завантажити деталі", and publish stayed blocked.
        viewModel.onEvent(PreviewAdEvent.CategorySelected(testCategory))
        advanceUntilIdle()

        assertEquals(AttributesLoadState.Loaded, viewModel.state.value.attributesLoadState)
        assertEquals(listOf("state"), viewModel.state.value.attributeItems.map { it.attribute.code })
        assertEquals(1, attributeRequests, "a category already loaded needs no second fetch")
    }

    @Test
    fun `a failed attributes fetch does not stop the next pick from loading`() = runTest(testDispatcher) {
        var attributeRequests = 0
        val engine = buildEngine {
            addHandler { request ->
                when {
                    request.url.encodedPath.contains("attributes") -> {
                        attributeRequests += 1
                        if (attributeRequests == 1) {
                            respond("{}", status = HttpStatusCode.InternalServerError, headers = jsonHeaders())
                        } else {
                            respond(STATE_ATTRIBUTE_JSON, status = HttpStatusCode.OK, headers = jsonHeaders())
                        }
                    }

                    else -> respond("{}", status = HttpStatusCode.OK, headers = jsonHeaders())
                }
            }
        }
        val harness = harness(engine, loggedInAccountStore())
        val viewModel = buildViewModel(harness)
        advanceUntilIdle()

        viewModel.onEvent(PreviewAdEvent.CategorySelected(testCategory))
        advanceUntilIdle()
        assertEquals(AttributesLoadState.Failed, viewModel.state.value.attributesLoadState)

        // Picking the category again is the seller's way to retry.
        viewModel.onEvent(PreviewAdEvent.CategorySelected(testCategory))
        advanceUntilIdle()

        assertEquals(AttributesLoadState.Loaded, viewModel.state.value.attributesLoadState)
        assertEquals(listOf("state"), viewModel.state.value.attributeItems.map { it.attribute.code })
    }

    @Test
    fun `Retry after a failed attributes fetch loads the same category's details and logs the outcome`() =
        runTest(testDispatcher) {
            var attributeRequests = 0
            val engine = buildEngine {
                addHandler { request ->
                    when {
                        request.url.encodedPath.contains("attributes") -> {
                            attributeRequests += 1
                            if (attributeRequests == 1) {
                                respond("{}", status = HttpStatusCode.InternalServerError, headers = jsonHeaders())
                            } else {
                                respond(STATE_ATTRIBUTE_JSON, status = HttpStatusCode.OK, headers = jsonHeaders())
                            }
                        }

                        else -> respond("{}", status = HttpStatusCode.OK, headers = jsonHeaders())
                    }
                }
            }
            val harness = harness(engine, loggedInAccountStore())
            val viewModel = buildViewModel(harness)
            advanceUntilIdle()

            viewModel.onEvent(PreviewAdEvent.CategorySelected(testCategory))
            advanceUntilIdle()
            assertEquals(AttributesLoadState.Failed, viewModel.state.value.attributesLoadState)

            viewModel.onEvent(PreviewAdEvent.RetryAttributes)
            advanceUntilIdle()

            assertEquals(AttributesLoadState.Loaded, viewModel.state.value.attributesLoadState)
            assertEquals(testCategory.id, viewModel.state.value.selectedCategory?.id)
            assertEquals(listOf("state"), viewModel.state.value.attributeItems.map { it.attribute.code })
            assertEquals(2, attributeRequests)
            val retryEvent = harness.analytics.events.single { it.first == AnalyticsEvents.AD_PREVIEW_ATTRIBUTES_RETRY }
            assertEquals("success", retryEvent.second["result"])
        }

    @Test
    fun `a draft opened offline keeps its category and Retry resolves it and loads its details`() =
        runTest(testDispatcher) {
            // Id 1 is UA's real-estate root, which the app leaves out of the tree.
            val draftCategory = OlxCategory(id = 37, label = "Electronics", parentId = null, isLeaf = true)
            var offline = true
            val engine = buildEngine {
                addHandler { request ->
                    val path = request.url.encodedPath
                    when {
                        offline && (path.endsWith("/categories") || path.contains("attributes")) ->
                            throw IOException("offline")

                        path.endsWith("/categories") -> respond(
                            """{"data":[{"id":${draftCategory.id},"name":"${draftCategory.label}","parent_id":0,"is_leaf":true}]}""",
                            status = HttpStatusCode.OK,
                            headers = jsonHeaders(),
                        )

                        path.contains("attributes") ->
                            respond(STATE_ATTRIBUTE_JSON, status = HttpStatusCode.OK, headers = jsonHeaders())

                        else -> respond("{}", status = HttpStatusCode.OK, headers = jsonHeaders())
                    }
                }
            }
            val harness = harness(engine, loggedInAccountStore())
            val viewModel = buildViewModel(harness, listing = testListing.copy(selectedCategoryId = draftCategory.id))
            advanceUntilIdle()

            assertEquals(AttributesLoadState.Failed, viewModel.state.value.attributesLoadState)
            assertTrue(viewModel.state.value.isSessionResolved, "the failed lookup must not stop the rest of the setup")

            offline = false
            viewModel.onEvent(PreviewAdEvent.RetryAttributes)
            advanceUntilIdle()

            assertEquals(draftCategory.id, viewModel.state.value.selectedCategory?.id)
            assertEquals(AttributesLoadState.Loaded, viewModel.state.value.attributesLoadState)
            assertEquals(listOf("state"), viewModel.state.value.attributeItems.map { it.attribute.code })
        }

    @Test
    fun `moving the cursor in the title does not ask OLX for a category again`() = runTest(testDispatcher) {
        var suggestionRequests = 0
        val engine = buildEngine {
            addHandler { request ->
                if (request.url.encodedPath.contains("categories/suggestion")) suggestionRequests += 1
                respond("{}", status = HttpStatusCode.OK, headers = jsonHeaders())
            }
        }
        val harness = harness(engine, loggedInAccountStore())
        val viewModel = buildViewModel(harness)
        advanceUntilIdle()
        assertEquals(1, suggestionRequests, "the generated title gets one suggestion on open")

        viewModel.titleState.edit { selection = TextRange(0) }
        Snapshot.sendApplyNotifications()
        advanceUntilIdle()
        assertEquals(1, suggestionRequests, "a cursor move is not a new title")

        // The harness's suggestion fails; a later real edit must still be asked about.
        viewModel.titleState.setTextAndPlaceCursorAtEnd("Another title for the advert")
        Snapshot.sendApplyNotifications()
        advanceUntilIdle()
        assertEquals(2, suggestionRequests)
    }

    @Test
    fun `price starts in the country's currency before OLX's currency list arrives`() = runTest(testDispatcher) {
        val engine = buildEngine {
            addHandler { respond(content = "", status = HttpStatusCode.InternalServerError) }
        }
        val harness = harness(engine, OlxAccountStore(InMemoryOlxKeyValueStore(), testJson))
        harness.countryStore.save(OlxCountry.RO)

        val viewModel = buildViewModel(harness)

        // The AI priced this listing in RON; labelling it ₴ would post 450 lei as 450 hryvnias.
        assertEquals("RON", viewModel.state.value.currency.code)
    }

    @Test
    fun `RemoveImage drops only that url, keeping the rest in order`() = runTest(testDispatcher) {
        val engine = buildEngine {
            addHandler { respond("{}", status = HttpStatusCode.OK, headers = jsonHeaders()) }
        }
        val harness = harness(engine, OlxAccountStore(InMemoryOlxKeyValueStore(), testJson))
        val viewModel = buildViewModel(harness)
        viewModel.setState { it.copy(images = listOf("a.jpg", "b.jpg", "c.jpg")) }

        viewModel.onEvent(PreviewAdEvent.RemoveImage("b.jpg"))

        assertEquals(listOf("a.jpg", "c.jpg"), viewModel.state.value.images)
    }

    @Test
    fun `undo restores a removed photo to its original position`() = runTest(testDispatcher) {
        val engine = buildEngine {
            addHandler { respond("{}", status = HttpStatusCode.OK, headers = jsonHeaders()) }
        }
        val harness = harness(engine, OlxAccountStore(InMemoryOlxKeyValueStore(), testJson))
        val viewModel = buildViewModel(harness)
        viewModel.setState { it.copy(images = listOf("a.jpg", "b.jpg", "c.jpg")) }

        viewModel.onEvent(PreviewAdEvent.RemoveImage("b.jpg"))
        assertEquals(listOf("a.jpg", "c.jpg"), viewModel.state.value.images)
        assertTrue(viewModel.state.value.canUndoRemoveImage)

        viewModel.onEvent(PreviewAdEvent.UndoRemoveImage)

        assertEquals(listOf("a.jpg", "b.jpg", "c.jpg"), viewModel.state.value.images)
        assertFalse(viewModel.state.value.canUndoRemoveImage, "the stack is empty once its only entry is restored")
    }

    @Test
    fun `two removes in a row undo one at a time, most recent first`() = runTest(testDispatcher) {
        val engine = buildEngine {
            addHandler { respond("{}", status = HttpStatusCode.OK, headers = jsonHeaders()) }
        }
        val harness = harness(engine, OlxAccountStore(InMemoryOlxKeyValueStore(), testJson))
        val viewModel = buildViewModel(harness)
        viewModel.setState { it.copy(images = listOf("a.jpg", "b.jpg", "c.jpg", "d.jpg")) }

        viewModel.onEvent(PreviewAdEvent.RemoveImage("b.jpg"))
        viewModel.onEvent(PreviewAdEvent.RemoveImage("d.jpg"))
        assertEquals(listOf("a.jpg", "c.jpg"), viewModel.state.value.images)

        viewModel.onEvent(PreviewAdEvent.UndoRemoveImage)
        assertEquals(listOf("a.jpg", "c.jpg", "d.jpg"), viewModel.state.value.images)
        assertTrue(viewModel.state.value.canUndoRemoveImage, "one more removal is still on the stack")

        viewModel.onEvent(PreviewAdEvent.UndoRemoveImage)
        assertEquals(listOf("a.jpg", "b.jpg", "c.jpg", "d.jpg"), viewModel.state.value.images)
        assertFalse(viewModel.state.value.canUndoRemoveImage)
    }

    @Test
    fun `a publish after removing a photo does not send it to OLX`() = runTest(testDispatcher) {
        val accountStore = OlxAccountStore(InMemoryOlxKeyValueStore(), testJson)
        accountStore.write(
            OlxAccountsRecord(
                accounts = listOf(account(localIndex = 1, olxUserId = 100L, accessToken = "token-a")),
                activeByCountry = mapOf("ua" to 1),
                nextLocalIndex = 2,
            ),
        )
        var postedBody: String? = null
        val engine = buildEngine {
            addHandler { request ->
                when {
                    request.url.encodedPath.contains("users/me") ->
                        respond(userJson(id = 100L, name = "Seller"), status = HttpStatusCode.OK, headers = jsonHeaders())

                    request.url.encodedPath.contains("adverts") && request.method == HttpMethod.Post -> {
                        postedBody = (request.body as io.ktor.http.content.TextContent).text
                        respond(postAdvertJson(id = 7L), status = HttpStatusCode.OK, headers = jsonHeaders())
                    }

                    else -> respond("{}", status = HttpStatusCode.OK, headers = jsonHeaders())
                }
            }
        }
        val harness = harness(engine, accountStore)
        val viewModel = buildViewModel(harness)
        viewModel.setState {
            it.copy(
                selectedCategory = testCategory,
                location = testLocation,
                attributesLoadState = AttributesLoadState.Loaded,
                images = listOf("kept.jpg", "removed.jpg"),
            )
        }

        viewModel.onEvent(PreviewAdEvent.RemoveImage("removed.jpg"))
        viewModel.onEvent(PreviewAdEvent.Publish)
        advanceUntilIdle()

        val body = postedBody
        assertTrue(body != null && body.contains("kept.jpg"), "the photo the seller kept must still reach OLX")
        assertTrue(
            body != null && !body.contains("removed.jpg"),
            "OLX's per-category photos_limit is only knowable after a category is assigned - this removal is the seller's way under it",
        )
    }

    /**
     * The publish-confirm sheet hides the remove button on the last remaining photo (product
     * decision, not an OLX rule - see [PreviewAdContract.PreviewAdEvent.RemoveImage]'s KDoc), so
     * this state isn't reachable through the UI. The ViewModel itself still has to handle it
     * correctly if it is ever reached some other way: `images` is absent from `POST /adverts`'s
     * required list, and OLX's `Category` schema allows `photos_limit: 0` on real categories, so
     * an empty image list is not something publish should choke on.
     */
    @Test
    fun `removing every photo still allows a publish`() = runTest(testDispatcher) {
        val accountStore = OlxAccountStore(InMemoryOlxKeyValueStore(), testJson)
        accountStore.write(
            OlxAccountsRecord(
                accounts = listOf(account(localIndex = 1, olxUserId = 100L, accessToken = "token-a")),
                activeByCountry = mapOf("ua" to 1),
                nextLocalIndex = 2,
            ),
        )
        var postAdvertRequests = 0
        val engine = buildEngine {
            addHandler { request ->
                when {
                    request.url.encodedPath.contains("users/me") ->
                        respond(userJson(id = 100L, name = "Seller"), status = HttpStatusCode.OK, headers = jsonHeaders())

                    request.url.encodedPath.contains("adverts") && request.method == HttpMethod.Post -> {
                        postAdvertRequests += 1
                        respond(postAdvertJson(id = 7L), status = HttpStatusCode.OK, headers = jsonHeaders())
                    }

                    else -> respond("{}", status = HttpStatusCode.OK, headers = jsonHeaders())
                }
            }
        }
        val harness = harness(engine, accountStore)
        val viewModel = buildViewModel(harness)
        viewModel.setState {
            it.copy(
                selectedCategory = testCategory,
                location = testLocation,
                attributesLoadState = AttributesLoadState.Loaded,
                images = listOf("only.jpg"),
            )
        }
        val effects = mutableListOf<PreviewAdEffect>()
        backgroundScope.launch { viewModel.effects.collect { effects += it } }

        viewModel.onEvent(PreviewAdEvent.RemoveImage("only.jpg"))
        viewModel.onEvent(PreviewAdEvent.Publish)
        advanceUntilIdle()

        assertEquals(1, postAdvertRequests)
        assertEquals(1, effects.filterIsInstance<PreviewAdEffect.PublishSuccess>().size)
    }

    @Test
    fun `a removed photo survives the saved-state round trip`() = runTest(testDispatcher) {
        val engine = buildEngine {
            addHandler { respond("{}", status = HttpStatusCode.OK, headers = jsonHeaders()) }
        }
        val harness = harness(engine, OlxAccountStore(InMemoryOlxKeyValueStore(), testJson))
        val savedStateHandle = SavedStateHandle()
        val viewModel = buildViewModel(harness, savedStateHandle)
        viewModel.setState { it.copy(images = listOf("a.jpg", "b.jpg")) }
        // Lets the saved-state pipeline's collector actually start and persist this state, rather
        // than both setState calls collapsing into one StateFlow-conflated snapshot below.
        advanceUntilIdle()

        viewModel.onEvent(PreviewAdEvent.RemoveImage("b.jpg"))
        advanceUntilIdle()

        val persisted = savedStateHandle.get<String>("preview_ad_saved_state")
        assertTrue(persisted != null && persisted.contains("a.jpg"), "the photo that survived removal must be persisted")
        assertTrue(
            persisted != null && !persisted.contains("b.jpg"),
            "a process death after removal must not resurrect the removed photo",
        )
    }

    @Test
    fun `editing the title updates the draft after the debounce`() = runTest(testDispatcher) {
        val engine = buildEngine {
            addHandler { respond("{}", status = HttpStatusCode.OK, headers = jsonHeaders()) }
        }
        val harness = harness(engine, OlxAccountStore(InMemoryOlxKeyValueStore(), testJson))
        // What the model filled, and the attempt that produced the text: a guest preview never
        // loads an attribute list, and a title edit must not wipe either from the draft.
        val seeded = assertNotNull(harness.draftsRepository.get(TestSessionId))
        harness.draftsRepository.upsert(
            seeded.copy(
                listing = seeded.listing.copy(
                    filledAttributes = mapOf("color" to listOf(OlxAttributeValue(code = "red", label = "Red"))),
                    lastAttemptId = "attempt-1",
                ),
            ),
        )
        val viewModel = buildViewModel(harness)
        // Lets the draft stream's collectors start, so the edit below is what they react to.
        runCurrent()

        viewModel.titleState.setTextAndPlaceCursorAtEnd("New title")
        // snapshotFlow re-evaluates only after a snapshot apply notification. The UI runtime sends
        // it; a unit test has to.
        Snapshot.sendApplyNotifications()
        advanceTimeBy(501)
        runCurrent()

        val stored = assertNotNull(harness.draftsRepository.get(TestSessionId)).listing
        assertEquals("New title", stored.advertisement.title)
        assertEquals(listOf(OlxAttributeValue(code = "red", label = "Red")), stored.filledAttributes["color"])
        assertEquals("attempt-1", stored.lastAttemptId)
    }

    @Test
    fun `editing the price records the seller's price and keeps the model's suggestion`() = runTest(testDispatcher) {
        val engine = buildEngine {
            addHandler { respond("{}", status = HttpStatusCode.OK, headers = jsonHeaders()) }
        }
        val harness = harness(engine, OlxAccountStore(InMemoryOlxKeyValueStore(), testJson))
        val viewModel = buildViewModel(harness)
        runCurrent()

        viewModel.onEvent(PreviewAdEvent.OnPriceChanged(150f))
        advanceTimeBy(501)
        runCurrent()

        val listing = assertNotNull(harness.draftsRepository.get(TestSessionId)).listing
        assertEquals(150f, listing.sellerPrice)
        assertEquals(
            100f,
            listing.advertisement.suggestedPrice,
            "the suggestion is what the published price is later measured against",
        )
    }

    @Test
    fun `closing the preview writes an edit younger than the debounce`() = runTest(testDispatcher) {
        val engine = buildEngine {
            addHandler { respond("{}", status = HttpStatusCode.OK, headers = jsonHeaders()) }
        }
        val harness = harness(engine, OlxAccountStore(InMemoryOlxKeyValueStore(), testJson))
        val viewModel = buildViewModel(harness)
        runCurrent()

        viewModel.titleState.setTextAndPlaceCursorAtEnd("Edited right before leaving")
        Snapshot.sendApplyNotifications()
        // The edit reaches the sync stream but not yet the debounce: nothing is written.
        runCurrent()
        assertEquals("A perfectly fine test title", harness.draftsRepository.get(TestSessionId)?.listing?.advertisement?.title)

        // What leaving the screen does to the ViewModel: cleared through its store, which cancels
        // viewModelScope and calls onCleared.
        ViewModelStore().apply { put("preview", viewModel) }.clear()
        advanceUntilIdle()

        assertEquals("Edited right before leaving", harness.draftsRepository.get(TestSessionId)?.listing?.advertisement?.title)
    }

    @Test
    fun `a reopened draft publishes with the external id its earlier attempt sent`() = runTest(testDispatcher) {
        // The earlier attempt's POST left the device and its answer was lost; the seller closed
        // the preview and reopened the draft. Publish must look the id up before posting again -
        // the same guard a process-death restore gets from the saved state.
        val accountStore = OlxAccountStore(InMemoryOlxKeyValueStore(), testJson)
        accountStore.write(
            OlxAccountsRecord(
                accounts = listOf(account(localIndex = 1, olxUserId = 100L, accessToken = "token-a")),
                activeByCountry = mapOf("ua" to 1),
                nextLocalIndex = 2,
            ),
        )
        var lookedUp: String? = null
        var postAdvertRequests = 0
        val engine = buildEngine {
            addHandler { request ->
                when {
                    request.url.encodedPath.contains("users/me") ->
                        respond(userJson(id = 100L, name = "Seller"), status = HttpStatusCode.OK, headers = jsonHeaders())

                    request.url.parameters["external_id"] != null -> {
                        lookedUp = request.url.parameters["external_id"]
                        respond(emptyAdvertsListJson(), status = HttpStatusCode.OK, headers = jsonHeaders())
                    }

                    request.url.encodedPath.contains("adverts") && request.method == HttpMethod.Post -> {
                        postAdvertRequests += 1
                        respond(postAdvertJson(id = 8L), status = HttpStatusCode.OK, headers = jsonHeaders())
                    }

                    else -> respond("{}", status = HttpStatusCode.OK, headers = jsonHeaders())
                }
            }
        }
        val harness = harness(engine, accountStore)
        val viewModel = buildViewModel(
            harness,
            listing = testListing.copy(publishExternalId = "attempt-that-was-cut-off"),
        )
        viewModel.setState { it.copy(selectedCategory = testCategory, location = testLocation, attributesLoadState = AttributesLoadState.Loaded) }
        val effects = mutableListOf<PreviewAdEffect>()
        backgroundScope.launch { viewModel.effects.collect { effects += it } }

        viewModel.onEvent(PreviewAdEvent.Publish)
        advanceUntilIdle()

        assertEquals("attempt-that-was-cut-off", lookedUp, "the reopened draft's attempt id must be looked up before any POST")
        assertEquals(1, postAdvertRequests, "nothing live under that id, so the POST goes ahead")
        assertEquals(1, effects.filterIsInstance<PreviewAdEffect.PublishSuccess>().size)
    }

    @Test
    fun `opening a draft without changing anything does not rewrite it`() = runTest(testDispatcher) {
        val engine = buildEngine {
            addHandler { respond("{}", status = HttpStatusCode.OK, headers = jsonHeaders()) }
        }
        val harness = harness(engine, OlxAccountStore(InMemoryOlxKeyValueStore(), testJson))
        val seeded = assertNotNull(harness.draftsRepository.get(TestSessionId))
        buildViewModel(harness)

        runCurrent()
        advanceTimeBy(501)
        runCurrent()

        assertEquals(
            seeded,
            harness.draftsRepository.get(TestSessionId),
            "a rewrite would move the draft to the top of Drafts for nothing",
        )
    }

    @Test
    fun `a successful publish deletes the draft`() = runTest(testDispatcher) {
        val accountStore = OlxAccountStore(InMemoryOlxKeyValueStore(), testJson)
        accountStore.write(
            OlxAccountsRecord(
                accounts = listOf(account(localIndex = 1, olxUserId = 100L, accessToken = "token-a")),
                activeByCountry = mapOf("ua" to 1),
                nextLocalIndex = 2,
            ),
        )
        val engine = buildEngine {
            addHandler { request ->
                when {
                    request.url.encodedPath.contains("users/me") ->
                        respond(userJson(id = 100L, name = "Seller"), status = HttpStatusCode.OK, headers = jsonHeaders())

                    request.url.encodedPath.contains("adverts") && request.method == HttpMethod.Post ->
                        respond(postAdvertJson(id = 7L), status = HttpStatusCode.OK, headers = jsonHeaders())

                    else -> respond("{}", status = HttpStatusCode.OK, headers = jsonHeaders())
                }
            }
        }
        val harness = harness(engine, accountStore)
        val viewModel = buildViewModel(harness)
        viewModel.setState { it.copy(selectedCategory = testCategory, location = testLocation, attributesLoadState = AttributesLoadState.Loaded) }
        val effects = mutableListOf<PreviewAdEffect>()
        backgroundScope.launch { viewModel.effects.collect { effects += it } }
        assertNotNull(harness.draftsRepository.get(TestSessionId), "the draft exists until the listing is published")

        viewModel.onEvent(PreviewAdEvent.Publish)
        advanceUntilIdle()

        assertEquals(1, effects.filterIsInstance<PreviewAdEffect.PublishSuccess>().size)
        assertNull(harness.draftsRepository.get(TestSessionId), "a published listing must not stay in Drafts")
    }

    // --- test harness -----------------------------------------------------------------------

    private suspend fun loggedInAccountStore(): OlxAccountStore =
        OlxAccountStore(InMemoryOlxKeyValueStore(), testJson).apply {
            write(
                OlxAccountsRecord(
                    accounts = listOf(account(localIndex = 1, olxUserId = 100L, accessToken = "token-a")),
                    activeByCountry = mapOf("ua" to 1),
                    nextLocalIndex = 2,
                ),
            )
        }

    @Test
    fun `a polish prices the listing again, a hand-set price included, and keeps the title of the same item`() =
        runTest(testDispatcher) {
            val (harness, viewModel) = polishHarness(sameItem = true, title = "A different title")
            advanceUntilIdle()
            viewModel.onEvent(PreviewAdEvent.OnPriceChanged(120f))
            viewModel.onEvent(PreviewAdEvent.PolishInstructionChanged("make it shorter"))

            viewModel.onEvent(PreviewAdEvent.PolishDescription)
            advanceUntilIdle()

            val state = viewModel.state.value
            assertEquals(150f, state.price)
            assertEquals(1, state.priceRevision)
            assertEquals("A perfectly fine test title", viewModel.titleState.text.toString())
            assertEquals(
                "A polished test description that is long enough to publish.",
                viewModel.descriptionState.text.toString(),
            )
            val succeeded = harness.analytics.events.single { it.first == AnalyticsEvents.AD_DESCRIPTION_POLISH_SUCCEEDED }
            assertEquals(true, succeeded.second["same_item"])
            assertEquals(true, succeeded.second["price_was_hand_set"])
            assertEquals(25, succeeded.second["price_change_pct"])
        }

    @Test
    fun `changing the price a polish set is logged once, with whether it had been set by hand`() =
        runTest(testDispatcher) {
            val (harness, viewModel) = polishHarness(sameItem = true, title = "A perfectly fine test title")
            advanceUntilIdle()
            viewModel.onEvent(PreviewAdEvent.PolishInstructionChanged("make it shorter"))
            viewModel.onEvent(PreviewAdEvent.PolishDescription)
            advanceUntilIdle()

            // The field echoes the polished price back first; that is not an edit.
            viewModel.onEvent(PreviewAdEvent.OnPriceChanged(150f))
            viewModel.onEvent(PreviewAdEvent.OnPriceChanged(120f))
            viewModel.onEvent(PreviewAdEvent.OnPriceChanged(110f))

            val edited = harness.analytics.events.filter { it.first == AnalyticsEvents.AD_PRICE_EDITED_AFTER_POLISH }
            assertEquals(1, edited.size)
            assertEquals(false, edited.single().second["price_was_hand_set_before_polish"])
            assertEquals(-20, edited.single().second["change_pct"])
        }

    @Test
    fun `a polish that names a different item takes its title too`() = runTest(testDispatcher) {
        val (harness, viewModel) = polishHarness(sameItem = false, title = "Nike Air Max 90 size 42")
        advanceUntilIdle()
        viewModel.onEvent(PreviewAdEvent.PolishInstructionChanged("these are Nike Air Max 90, not Adidas"))

        viewModel.onEvent(PreviewAdEvent.PolishDescription)
        advanceUntilIdle()

        assertEquals("Nike Air Max 90 size 42", viewModel.titleState.text.toString())
        assertEquals(150f, viewModel.state.value.price)
        val succeeded = harness.analytics.events.single { it.first == AnalyticsEvents.AD_DESCRIPTION_POLISH_SUCCEEDED }
        assertEquals(false, succeeded.second["same_item"])
        assertFalse(viewModel.state.value.isPolishingDescription)
    }

    @Test
    fun `a polish highlights the fields it changed, and a polish that changes nothing highlights none`() =
        runTest(testDispatcher) {
            val (_, viewModel) = polishHarness(sameItem = true, title = "A perfectly fine test title")
            advanceUntilIdle()
            viewModel.onEvent(PreviewAdEvent.PolishInstructionChanged("make it shorter"))
            viewModel.onEvent(PreviewAdEvent.PolishDescription)
            advanceUntilIdle()

            // The title of the same item is unchanged, so it is not highlighted.
            assertEquals(setOf(ListingField.Description, ListingField.Price), viewModel.state.value.changedFields)
            assertEquals(1, viewModel.state.value.changedFieldsRevision)

            // The same answer again leaves every field as it is.
            viewModel.onEvent(PreviewAdEvent.PolishInstructionChanged("make it shorter"))
            viewModel.onEvent(PreviewAdEvent.PolishDescription)
            advanceUntilIdle()

            assertEquals(1, viewModel.state.value.changedFieldsRevision)
        }

    @Test
    fun `a polish that names a different item highlights its title too`() = runTest(testDispatcher) {
        val (_, viewModel) = polishHarness(sameItem = false, title = "Nike Air Max 90 size 42")
        advanceUntilIdle()
        viewModel.onEvent(PreviewAdEvent.PolishInstructionChanged("these are Nike Air Max 90, not Adidas"))

        viewModel.onEvent(PreviewAdEvent.PolishDescription)
        advanceUntilIdle()

        assertEquals(
            setOf(ListingField.Title, ListingField.Description, ListingField.Price),
            viewModel.state.value.changedFields,
        )
    }

    @Test
    fun `Publish does nothing while a regeneration or a polish is rewriting the listing`() = runTest(testDispatcher) {
        var postAdvertRequests = 0
        val engine = buildEngine {
            addHandler { request ->
                when {
                    request.url.encodedPath.contains("users/me") ->
                        respond(userJson(id = 100L, name = "Seller"), status = HttpStatusCode.OK, headers = jsonHeaders())

                    request.url.encodedPath.contains("adverts") && request.method == HttpMethod.Post -> {
                        postAdvertRequests += 1
                        respond(postAdvertJson(id = 7L), status = HttpStatusCode.OK, headers = jsonHeaders())
                    }

                    else -> respond("{}", status = HttpStatusCode.OK, headers = jsonHeaders())
                }
            }
        }
        val harness = harness(engine, loggedInAccountStore())
        val viewModel = buildViewModel(harness)
        viewModel.setState { it.copy(selectedCategory = testCategory, location = testLocation, attributesLoadState = AttributesLoadState.Loaded) }
        val effects = mutableListOf<PreviewAdEffect>()
        backgroundScope.launch { viewModel.effects.collect { effects += it } }

        viewModel.setState { it.copy(isRegeneratingDescription = true) }
        viewModel.onEvent(PreviewAdEvent.Publish)
        advanceUntilIdle()
        viewModel.setState { it.copy(isRegeneratingDescription = false, isPolishingDescription = true) }
        viewModel.onEvent(PreviewAdEvent.Publish)
        advanceUntilIdle()

        assertEquals(0, postAdvertRequests)
        assertTrue(effects.none { it is PreviewAdEffect.PublishSuccess || it is PreviewAdEffect.PublishFailure })

        // Once the rewrite has landed, the same Publish goes through.
        viewModel.setState { it.copy(isPolishingDescription = false) }
        viewModel.onEvent(PreviewAdEvent.Publish)
        advanceUntilIdle()

        assertEquals(1, postAdvertRequests)
    }

    @Test
    fun `a polish continues the listing conversation without sending the photos again`() = runTest(testDispatcher) {
        val requests = mutableListOf<String>()
        val (_, viewModel) = polishHarness(
            sameItem = true,
            title = "A perfectly fine test title",
            listing = chainedListing,
            openAiRequests = requests,
        )
        advanceUntilIdle()
        viewModel.onEvent(PreviewAdEvent.PolishInstructionChanged("make it shorter"))

        viewModel.onEvent(PreviewAdEvent.PolishDescription)
        advanceUntilIdle()

        val request = requests.single()
        assertTrue(request.contains("\"previous_response_id\":\"resp_listing\""))
        assertFalse(request.contains("input_image"))
        assertEquals("resp_polish", viewModel.state.value.conversationResponseId)
    }

    @Test
    fun `a polish whose conversation OpenAI no longer has runs again with the photos`() = runTest(testDispatcher) {
        val requests = mutableListOf<String>()
        val (_, viewModel) = polishHarness(
            sameItem = true,
            title = "A perfectly fine test title",
            listing = chainedListing,
            openAiRequests = requests,
            refuseChainedTurn = true,
        )
        advanceUntilIdle()
        viewModel.onEvent(PreviewAdEvent.PolishInstructionChanged("make it shorter"))

        viewModel.onEvent(PreviewAdEvent.PolishDescription)
        advanceUntilIdle()

        assertEquals(2, requests.size)
        assertFalse(requests[1].contains("previous_response_id"))
        assertTrue(requests[1].contains("input_image"))
        assertEquals(150f, viewModel.state.value.price)
        assertEquals("resp_polish", viewModel.state.value.conversationResponseId)
    }

    @Test
    fun `a polish that names a different item asks about its AI picks again`() = runTest(testDispatcher) {
        val accountStore = OlxAccountStore(InMemoryOlxKeyValueStore(), testJson)
        accountStore.write(
            OlxAccountsRecord(
                accounts = listOf(account(localIndex = 1, olxUserId = 100L, accessToken = "token-a")),
                activeByCountry = mapOf("ua" to 1),
                nextLocalIndex = 2,
            ),
        )
        val engine = buildEngine {
            addHandler { request ->
                val path = request.url.encodedPath
                val body = when {
                    path.endsWith("responses") -> polishResponseJson(
                        sameItem = false,
                        title = "Nike Air Max 90 size 42",
                        description = "A polished test description that is long enough to publish.",
                        price = 150,
                    )

                    path.endsWith("decisions") ->
                        """{"answers":[{"type":"choice","name":"state","choice":"Вживане","confidence":0.3,""" +
                            """"probabilities":[{"value":"Вживане","probability":0.3}]}],"model":"gpt-6-luna",""" +
                            """"usage":{"input_tokens":1,"input_tokens_details":{"cached_tokens":0,"cache_write_tokens":0},""" +
                            """"output_tokens":0,"output_tokens_details":{"reasoning_tokens":0},"total_tokens":1}}"""

                    path.endsWith("categories/suggestion") -> """{"data":[{"id":"987654"}]}"""
                    path.endsWith("attributes") -> STATE_ATTRIBUTE_JSON
                    path.endsWith("categories") ->
                        """{"data":[{"id":987654,"name":"Sneakers","parent_id":null,"is_leaf":true}]}"""

                    else -> "{}"
                }
                respond(body, status = HttpStatusCode.OK, headers = jsonHeaders())
            }
        }
        val used = OlxAttributeValue(code = "used", label = "Вживане")
        val viewModel = buildViewModel(
            harness = harness(engine, accountStore),
            listing = testListing.copy(
                filledAttributes = mapOf("state" to listOf(used)),
                aiFilledAttributes = mapOf("state" to AiFilledAttribute(value = used, confidence = 0.3)),
            ),
            openAiEngine = engine,
        )
        advanceUntilIdle()
        assertEquals(listOf("state"), viewModel.state.value.aiPicks.map { it.attribute.code })

        viewModel.onEvent(PreviewAdEvent.AiPickConfirmed("state"))
        advanceUntilIdle()
        assertEquals(emptyList(), viewModel.state.value.aiPicks)

        viewModel.onEvent(PreviewAdEvent.PolishInstructionChanged("these are Nike Air Max 90, not Adidas"))
        viewModel.onEvent(PreviewAdEvent.PolishDescription)
        advanceUntilIdle()

        assertEquals(listOf("state"), viewModel.state.value.aiPicks.map { it.attribute.code })
    }

    private val chainedListing = testListing.copy(
        advertisement = testListing.advertisement.copy(images = listOf("https://example.com/photo1.jpg")),
        conversationResponseId = "resp_listing",
    )

    private fun polishResponseJson(sameItem: Boolean, title: String, description: String, price: Int): String {
        val listing = """{"sameItem":$sameItem,"title":"$title","description":"$description",""" +
            """"suggestedPrice":$price,"minPrice":${price - 50},"maxPrice":${price + 50}}"""
        return """{"id":"resp_polish","status":"completed","output":[{"id":"msg_1","type":"message","role":"assistant",""" +
            """"content":[{"type":"output_text","text":${Json.encodeToString(String.serializer(), listing)}}]}]}"""
    }

    private suspend fun polishHarness(
        sameItem: Boolean,
        title: String,
        listing: AdvertisementWithAttributes = testListing,
        openAiRequests: MutableList<String> = mutableListOf(),
        refuseChainedTurn: Boolean = false,
    ): Pair<TestHarness, PreviewAdViewModel> {
        val accountStore = OlxAccountStore(InMemoryOlxKeyValueStore(), testJson)
        accountStore.write(
            OlxAccountsRecord(
                accounts = listOf(account(localIndex = 1, olxUserId = 100L, accessToken = "token-a")),
                activeByCountry = mapOf("ua" to 1),
                nextLocalIndex = 2,
            ),
        )
        val engine = buildEngine {
            addHandler { request ->
                if (request.url.encodedPath.endsWith("responses")) {
                    val body = request.body.toByteArray().decodeToString()
                    openAiRequests += body
                    if (refuseChainedTurn && body.contains("previous_response_id")) {
                        return@addHandler respond(
                            """{"error":{"message":"Previous response not found.","type":"invalid_request_error"}}""",
                            status = HttpStatusCode.NotFound,
                            headers = jsonHeaders(),
                        )
                    }
                    respond(
                        polishResponseJson(
                            sameItem = sameItem,
                            title = title,
                            description = "A polished test description that is long enough to publish.",
                            price = 150,
                        ),
                        status = HttpStatusCode.OK,
                        headers = jsonHeaders(),
                    )
                } else {
                    respond("{}", status = HttpStatusCode.OK, headers = jsonHeaders())
                }
            }
        }
        val harness = harness(engine, accountStore)
        return harness to buildViewModel(harness, listing = listing, openAiEngine = engine)
    }

    private fun buildEngine(block: MockEngineConfig.() -> Unit): MockEngine {
        val config = MockEngineConfig().apply(block)
        config.dispatcher = testDispatcher
        return MockEngine(config)
    }

    private fun userJson(id: Long, name: String) =
        """{"data":{"id":$id,"email":"seller@example.com","name":"$name"}}"""

    private fun postAdvertJson(id: Long) =
        """{"data":{"id":$id,"status":"new","url":"https://www.olx.ua/d/obyavlenie/test-ID$id.html"}}"""

    /** `GET adverts` returns a list under `data`, unlike `POST adverts`, which returns one object. */
    private fun advertsListJson(id: Long) =
        """{"data":[{"id":$id,"status":"active","url":"https://www.olx.ua/d/obyavlenie/test-ID$id.html"}]}"""

    private fun emptyAdvertsListJson() = """{"data":[]}"""

    private fun jsonHeaders() = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())

    private fun account(
        localIndex: Int,
        olxUserId: Long?,
        accessToken: String,
        countryCode: String = "ua",
        profile: OlxProfileSnapshot? = OlxProfileSnapshot(
            name = "Seller $localIndex",
            email = "seller$localIndex@example.com",
            avatarUrl = null,
            isBusiness = false,
        ),
    ) = OlxAccountRecord(
        localIndex = localIndex,
        countryCode = countryCode,
        olxUserId = olxUserId,
        tokens = OlxTokens(
            accessToken = accessToken,
            refreshToken = "refresh-$localIndex",
            expiresInSeconds = 86_400,
            tokenType = "bearer",
            scope = "v2 read write",
            issuedAtEpochSeconds = 0,
        ),
        lastUsedAtEpochSeconds = 0,
        lastRefreshedAtEpochSeconds = 0,
        state = OlxAccountState.Usable,
        profile = profile,
    )

    private fun buildViewModel(
        harness: TestHarness,
        savedStateHandle: SavedStateHandle = SavedStateHandle(),
        listing: AdvertisementWithAttributes = testListing,
        openAiEngine: MockEngine? = null,
    ): PreviewAdViewModel {
        return PreviewAdViewModel(
            filledAdvertisement = listing,
            categoriesRepository = harness.categoriesRepository,
            locationRepository = harness.locationRepository,
            olxApiClient = harness.olxApiClient,
            currencyRepository = CurrencyRepository(harness.olxApiClient, harness.countryStore),
            attributeValidator = AttributeValidator(),
            authRepository = harness.authRepository,
            accountRepository = harness.repository,
            olxCountryStore = harness.countryStore,
            adFlowTimerStore = AdFlowTimerStore(),
            savedStateHandle = savedStateHandle,
            json = testJson,
            analytics = harness.analytics,
            openAiClient = OpenAIClient(
                openAI = OpenAI(
                    config = OpenAIConfig(token = "test-token", engine = openAiEngine, retry = RetryStrategy(maxRetries = 0)),
                ),
                json = testJson,
            ),
            adGenerationLogRepository = NoOpAdGenerationLogRepository,
            advertOutcomeStore = AdvertOutcomeStore(InMemoryOlxKeyValueStore(), testJson),
            reviewPromptCoordinator = harness.reviewPromptCoordinator,
            draftsRepository = harness.draftsRepository,
            // Same scheduler as everything else, so advanceUntilIdle() runs an onCleared flush.
            applicationScope = CoroutineScope(testDispatcher),
        )
    }

    private suspend fun harness(engine: MockEngine, accountStore: OlxAccountStore): TestHarness {
        val analytics = FakeAnalytics()
        val countryStore = OlxCountryStore(InMemoryOlxKeyValueStore(), analytics).apply { save(OlxCountry.UA) }
        val errorParser = OlxRemoteErrorParser(testJson)
        val unauthenticatedHttpClient = createOlxHttpClient(engine)
        val authorizedHttpClient = createOlxAuthorizedHttpClient(
            authRefreshClient = unauthenticatedHttpClient,
            credentialsProvider = TestCredentialsProvider(),
            accountStore = accountStore,
            countryStore = countryStore,
            errorParser = errorParser,
            engine = engine,
        )
        val olxApiClient = OlxApiClient(httpClient = authorizedHttpClient, json = testJson, errorParser = errorParser)
        val unauthenticatedOlxApiClient = OlxApiClient(httpClient = unauthenticatedHttpClient, json = testJson, errorParser = errorParser)
        val authRepository = OlxAuthRepository(
            httpClient = unauthenticatedHttpClient,
            credentialsProvider = TestCredentialsProvider(),
            accountStore = accountStore,
            countryStore = countryStore,
            authSessionStore = OlxAuthSessionStore(InMemoryOlxKeyValueStore(), testJson),
            redirectHandler = TestRedirectHandler(),
            guestModeStore = GuestModeStore(InMemoryOlxKeyValueStore()),
            errorParser = errorParser,
        )
        val analyticsConsentRepository = AnalyticsConsentRepository(
            store = AnalyticsConsentStore(InMemoryOlxKeyValueStore()),
            analytics = analytics,
            applicationScope = CoroutineScope(Dispatchers.Default),
        )
        val locationRepository = LocationRepository(
            locationProvider = FakeLocationProvider(),
            olxApiClient = olxApiClient,
            locationStore = LocationStore(InMemoryOlxKeyValueStore(), testJson),
            countryStore = countryStore,
        )
        val draftsRepository = InMemoryDraftsRepository().apply {
            upsert(
                Draft(
                    id = TestSessionId,
                    countryCode = "ua",
                    createdAtEpochSeconds = SeededDraftEpochSeconds,
                    updatedAtEpochSeconds = SeededDraftEpochSeconds,
                    listing = testListing,
                ),
            )
        }
        val repository = SellerAccountRepository(
            authRepository = authRepository,
            olxApiClient = olxApiClient,
            unauthenticatedOlxApiClient = unauthenticatedOlxApiClient,
            authorizedHttpClient = authorizedHttpClient,
            unauthenticatedHttpClient = unauthenticatedHttpClient,
            accountStore = accountStore,
            locationRepository = locationRepository,
            olxCountryStore = countryStore,
            draftMediaFileStore = FakeDraftMediaFileStore,
            advertOutcomeStore = AdvertOutcomeStore(InMemoryOlxKeyValueStore(), testJson),
            draftsRepository = draftsRepository,
            generateAdInputStore = GenerateAdInputStore(),
            analyticsConsentRepository = analyticsConsentRepository,
            errorParser = errorParser,
            analytics = analytics,
        )
        val categoriesRepository = CategoriesRepository(
            olxApiClient = olxApiClient,
            appApiClient = olxApiClient,
            accountStore = OlxAccountStore(InMemoryOlxKeyValueStore(), testJson),
            mapper = CategoriesMapper(),
            countryStore = countryStore,
        )
        val reviewPromptStore = ReviewPromptStore(InMemoryOlxKeyValueStore())
        return TestHarness(
            repository,
            olxApiClient,
            authRepository,
            countryStore,
            categoriesRepository,
            locationRepository,
            analytics,
            reviewPromptStore,
            ReviewPromptCoordinator(store = reviewPromptStore, analytics = analytics),
            draftsRepository,
        )
    }

    private data class TestHarness(
        val repository: SellerAccountRepository,
        val olxApiClient: OlxApiClient,
        val authRepository: OlxAuthRepository,
        val countryStore: OlxCountryStore,
        val categoriesRepository: CategoriesRepository,
        val locationRepository: LocationRepository,
        val analytics: FakeAnalytics,
        val reviewPromptStore: ReviewPromptStore,
        val reviewPromptCoordinator: ReviewPromptCoordinator,
        val draftsRepository: InMemoryDraftsRepository,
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

    private object FakeDraftMediaFileStore : DraftMediaFileStore {
        override suspend fun persist(file: KmpFile): PersistedDraftPhoto? = null
        override fun restore(photo: DraftPhoto): KmpFile? = null
        override fun stablePath(file: KmpFile): String? = null
        override suspend fun delete(photos: List<DraftPhoto>) {}
        override suspend fun deleteAll() {}
    }
}
