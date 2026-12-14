package com.sirelon.sellsnap.features.auth.presentation

import com.sirelon.sellsnap.features.seller.profile.presentation.ProfileContract
import com.sirelon.sellsnap.features.seller.profile.presentation.ProfileViewModel
import com.mohamedrejeb.calf.io.KmpFile
import com.sirelon.sellsnap.analytics.Analytics
import com.sirelon.sellsnap.analytics.AnalyticsEvents
import com.sirelon.sellsnap.features.auth.data.InMemoryOlxKeyValueStore
import com.sirelon.sellsnap.features.common.presentation.awaitEffect
import com.sirelon.sellsnap.features.media.upload.DraftMediaFileStore
import com.sirelon.sellsnap.features.media.upload.DraftPhoto
import com.sirelon.sellsnap.features.media.upload.PersistedDraftPhoto
import com.sirelon.sellsnap.features.seller.ad.generate_ad.GenerateAdInputStore
import com.sirelon.sellsnap.features.seller.auth.data.GuestModeStore
import com.sirelon.sellsnap.features.seller.auth.data.OlxAccountStore
import com.sirelon.sellsnap.features.seller.auth.data.OlxApiClient
import com.sirelon.sellsnap.features.seller.auth.data.OlxAuthRepository
import com.sirelon.sellsnap.features.seller.auth.data.OlxAuthSessionStore
import com.sirelon.sellsnap.features.seller.auth.data.OlxCountryStore
import com.sirelon.sellsnap.features.seller.auth.data.OlxCredentialsProvider
import com.sirelon.sellsnap.features.seller.auth.data.OlxRedirectHandler
import com.sirelon.sellsnap.features.seller.auth.data.OlxRemoteErrorParser
import com.sirelon.sellsnap.features.seller.auth.data.createOlxAuthorizedHttpClient
import com.sirelon.sellsnap.features.seller.auth.data.createOlxHttpClient
import com.sirelon.sellsnap.features.seller.auth.domain.OlxAuthCallback
import com.sirelon.sellsnap.features.seller.auth.domain.OlxCountry
import com.sirelon.sellsnap.features.seller.auth.domain.SellerSessionMode
import com.sirelon.sellsnap.features.seller.auth.presentation.OlxAuthDismissReason
import com.sirelon.sellsnap.features.seller.auth.presentation.SellerAuthContract
import com.sirelon.sellsnap.features.seller.auth.presentation.SellerAuthViewModel
import com.sirelon.sellsnap.features.seller.drafts.InMemoryDraftsRepository
import com.sirelon.sellsnap.features.seller.location.FakeLocationProvider
import com.sirelon.sellsnap.features.seller.location.data.LocationRepository
import com.sirelon.sellsnap.features.seller.location.data.LocationStore
import com.sirelon.sellsnap.features.seller.my_ads.data.AdvertOutcomeStore
import com.sirelon.sellsnap.features.seller.profile.data.SellerAccountRepository
import com.sirelon.sellsnap.startup.AnalyticsConsentRepository
import com.sirelon.sellsnap.startup.AnalyticsConsentStore
import io.ktor.client.engine.mock.MockEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.Json
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class SellerAuthViewModelTest {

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
    fun `closing the OLX login logs auth_abandoned and offers guest mode without entering it`() =
        runTest(testDispatcher) {
            val harness = harness(engine = MockEngine { error("No HTTP call expected.") })

            harness.viewModel.onEvent(SellerAuthContract.SellerAuthEvent.OlxAuthDismissed(OlxAuthDismissReason.UserCancelled))

            assertTrue(harness.analytics.events.any { it.first == AnalyticsEvents.AUTH_ABANDONED })
            assertTrue(harness.viewModel.state.value.showLoginClosedSheet)
            assertEquals(SellerAuthContract.SellerAuthStatus.Idle, harness.viewModel.state.value.status)
            assertEquals(SellerSessionMode.Unauthenticated, harness.authRepository.currentSession().mode)
        }

    @Test
    fun `closing the OLX login carries reason, country and time since auth_started`() =
        runTest(testDispatcher) {
            val harness = harness(engine = MockEngine { error("No HTTP call expected.") })

            harness.viewModel.onEvent(SellerAuthContract.SellerAuthEvent.CountryConfirmed(OlxCountry.UA))
            harness.viewModel.effects.awaitEffect<SellerAuthContract.SellerAuthEffect.LaunchOlxAuthFlow>()
            harness.viewModel.onEvent(SellerAuthContract.SellerAuthEvent.OlxAuthDismissed(OlxAuthDismissReason.UserCancelled))
            harness.viewModel.effects.awaitEffect<SellerAuthContract.SellerAuthEffect.LaunchOlxAuthFlow>()
            harness.viewModel.onEvent(SellerAuthContract.SellerAuthEvent.OlxAuthDismissed(OlxAuthDismissReason.UserCancelled))

            val params = harness.analytics.events.first { it.first == AnalyticsEvents.AUTH_ABANDONED }.second
            assertEquals("user_cancelled", params["reason"])
            assertEquals("ua", params["country"])
            assertTrue(assertIs<Long>(params["duration_ms"]) >= 0L)
            advanceUntilIdle()
            assertEquals(true, harness.sessionStore.read()?.abandoned)
        }

    @Test
    fun `the first close of a started login asks OLX for the code once more by itself`() =
        runTest(testDispatcher) {
            val harness = harness(engine = MockEngine { error("No HTTP call expected.") })

            harness.viewModel.onEvent(SellerAuthContract.SellerAuthEvent.CountryConfirmed(OlxCountry.UA))
            harness.viewModel.effects.awaitEffect<SellerAuthContract.SellerAuthEffect.LaunchOlxAuthFlow>()
            harness.viewModel.onEvent(SellerAuthContract.SellerAuthEvent.OlxAuthDismissed(OlxAuthDismissReason.UserCancelled))
            harness.viewModel.effects.awaitEffect<SellerAuthContract.SellerAuthEffect.LaunchOlxAuthFlow>()

            assertFalse(harness.viewModel.state.value.showLoginClosedSheet)
            val starts = harness.analytics.events.filter { it.first == AnalyticsEvents.AUTH_STARTED }.map { it.second["resumed"] }
            assertEquals(listOf("false", "true"), starts)
            advanceUntilIdle()
            assertEquals(false, harness.sessionStore.read()?.abandoned)
        }

    @Test
    fun `the second close of the same login shows the login-closed sheet`() =
        runTest(testDispatcher) {
            val harness = harness(engine = MockEngine { error("No HTTP call expected.") })

            harness.viewModel.onEvent(SellerAuthContract.SellerAuthEvent.CountryConfirmed(OlxCountry.UA))
            harness.viewModel.effects.awaitEffect<SellerAuthContract.SellerAuthEffect.LaunchOlxAuthFlow>()
            harness.viewModel.onEvent(SellerAuthContract.SellerAuthEvent.OlxAuthDismissed(OlxAuthDismissReason.UserCancelled))
            harness.viewModel.effects.awaitEffect<SellerAuthContract.SellerAuthEffect.LaunchOlxAuthFlow>()
            harness.viewModel.onEvent(SellerAuthContract.SellerAuthEvent.OlxAuthDismissed(OlxAuthDismissReason.UserCancelled))

            assertTrue(harness.viewModel.state.value.showLoginClosedSheet)
            assertEquals(2, harness.analytics.events.count { it.first == AnalyticsEvents.AUTH_STARTED })
        }

    @Test
    fun `profile connect from guest mode asks OLX once more after the first close`() =
        runTest(testDispatcher) {
            val harness = harness(engine = MockEngine { error("No HTTP call expected.") })
            val profile = harness.profileViewModel

            profile.onEvent(ProfileContract.ProfileEvent.LoginClicked)
            assertFalse(profile.effects.awaitEffect<ProfileContract.ProfileEffect.LaunchOlxAuthFlow>().forceReauth)
            val firstState = harness.sessionStore.read()?.state
            profile.onEvent(ProfileContract.ProfileEvent.OlxAuthDismissed(OlxAuthDismissReason.UserCancelled))
            assertFalse(profile.effects.awaitEffect<ProfileContract.ProfileEffect.LaunchOlxAuthFlow>().forceReauth)
            advanceUntilIdle()
            val resumed = harness.sessionStore.read()
            assertEquals(false, resumed?.abandoned)
            assertTrue(resumed?.state != firstState)

            profile.onEvent(ProfileContract.ProfileEvent.OlxAuthDismissed(OlxAuthDismissReason.UserCancelled))
            advanceUntilIdle()
            assertEquals(true, harness.sessionStore.read()?.abandoned)
        }

    @Test
    fun `profile add-account does not ask OLX again after a close`() =
        runTest(testDispatcher) {
            val harness = harness(engine = MockEngine { error("No HTTP call expected.") })
            val profile = harness.profileViewModel

            profile.onEvent(ProfileContract.ProfileEvent.AddAccountConfirmed)
            assertTrue(profile.effects.awaitEffect<ProfileContract.ProfileEffect.LaunchOlxAuthFlow>().forceReauth)
            profile.onEvent(ProfileContract.ProfileEvent.OlxAuthDismissed(OlxAuthDismissReason.UserCancelled))
            advanceUntilIdle()

            assertEquals(true, harness.sessionStore.read()?.abandoned)
        }

    @Test
    fun `a login page that never appeared is not asked again by itself`() =
        runTest(testDispatcher) {
            val harness = harness(engine = MockEngine { error("No HTTP call expected.") })

            harness.viewModel.onEvent(SellerAuthContract.SellerAuthEvent.CountryConfirmed(OlxCountry.UA))
            harness.viewModel.effects.awaitEffect<SellerAuthContract.SellerAuthEffect.LaunchOlxAuthFlow>()
            harness.viewModel.onEvent(SellerAuthContract.SellerAuthEvent.OlxAuthDismissed(OlxAuthDismissReason.LaunchFailed))

            assertTrue(harness.viewModel.state.value.showLoginClosedSheet)
            assertEquals(1, harness.analytics.events.count { it.first == AnalyticsEvents.AUTH_STARTED })
        }

    @Test
    fun `closing the OLX login before it was ever started carries no duration`() =
        runTest(testDispatcher) {
            val harness = harness(engine = MockEngine { error("No HTTP call expected.") })

            harness.viewModel.onEvent(SellerAuthContract.SellerAuthEvent.OlxAuthDismissed(OlxAuthDismissReason.SystemCancelled))

            val params = harness.analytics.events.single { it.first == AnalyticsEvents.AUTH_ABANDONED }.second
            assertEquals("system_cancelled", params["reason"])
            assertEquals("ua", params["country"])
            assertFalse(params.containsKey("duration_ms"))
        }

    @Test
    fun `an OLX authorization error is logged as auth_failed with its code`() = runTest(testDispatcher) {
        val harness = harness(engine = MockEngine { error("No HTTP call expected.") })

        harness.viewModel.onEvent(SellerAuthContract.SellerAuthEvent.CountryConfirmed(OlxCountry.UA))
        harness.viewModel.effects.awaitEffect<SellerAuthContract.SellerAuthEffect.LaunchOlxAuthFlow>()
        harness.viewModel.onCallbackReceived(
            "selolxai://olx-auth/callback?error=access_denied&error_description=denied&state=x",
        )
        harness.viewModel.effects.awaitEffect<SellerAuthContract.SellerAuthEffect.ShowMessage>()

        val params = harness.analytics.events.single { it.first == AnalyticsEvents.AUTH_FAILED }.second
        assertEquals("access_denied", params["reason"])
        assertEquals("ua", params["country"])
    }

    @Test
    fun `choosing guest mode on the login-closed sheet enters it with a connect-later hint and opens home`() =
        runTest(testDispatcher) {
            val harness = harness(engine = MockEngine { error("No HTTP call expected.") })

            harness.viewModel.onEvent(SellerAuthContract.SellerAuthEvent.OlxAuthDismissed(OlxAuthDismissReason.UserCancelled))
            harness.viewModel.onEvent(SellerAuthContract.SellerAuthEvent.LoginClosedGuestChosen)
            harness.viewModel.effects.awaitEffect<SellerAuthContract.SellerAuthEffect.OpenHome>()

            assertFalse(harness.viewModel.state.value.showLoginClosedSheet)
            assertEquals(SellerSessionMode.Guest, harness.authRepository.currentSession().mode)
            assertTrue(harness.authRepository.consumeGuestConnectHint())
        }

    @Test
    fun `try again on the login-closed sheet opens the OLX login again`() = runTest(testDispatcher) {
        val harness = harness(engine = MockEngine { error("No HTTP call expected.") })

        harness.viewModel.onEvent(SellerAuthContract.SellerAuthEvent.OlxAuthDismissed(OlxAuthDismissReason.UserCancelled))
        harness.viewModel.onEvent(SellerAuthContract.SellerAuthEvent.LoginClosedRetryChosen)
        harness.viewModel.effects.awaitEffect<SellerAuthContract.SellerAuthEffect.LaunchOlxAuthFlow>()

        assertFalse(harness.viewModel.state.value.showLoginClosedSheet)
        assertEquals(SellerSessionMode.Unauthenticated, harness.authRepository.currentSession().mode)
        val params = harness.analytics.events.single { it.first == AnalyticsEvents.OLX_LOGIN_CLOSED_CHOICE }.second
        assertEquals("try_again", params["choice"])
        assertTrue(harness.analytics.events.any { it.first == AnalyticsEvents.AUTH_STARTED })
    }

    @Test
    fun `dismissing the login-closed sheet stays put, not in guest mode`() = runTest(testDispatcher) {
        val harness = harness(engine = MockEngine { error("No HTTP call expected.") })

        harness.viewModel.onEvent(SellerAuthContract.SellerAuthEvent.OlxAuthDismissed(OlxAuthDismissReason.UserCancelled))
        harness.viewModel.onEvent(SellerAuthContract.SellerAuthEvent.LoginClosedSheetDismissed)

        assertFalse(harness.viewModel.state.value.showLoginClosedSheet)
        assertEquals(SellerSessionMode.Unauthenticated, harness.authRepository.currentSession().mode)
        assertFalse(harness.authRepository.consumeGuestConnectHint())
    }

    @Test
    fun `tapping a country stores it right away, before Continue`() = runTest(testDispatcher) {
        val harness = harness(engine = MockEngine { error("No HTTP call expected.") })

        harness.viewModel.onEvent(SellerAuthContract.SellerAuthEvent.CountrySelected(OlxCountry.PL))
        advanceUntilIdle()

        assertEquals(OlxCountry.PL, harness.countryStore.current)
    }

    @Test
    fun `continuing as guest does not set the connect-later hint`() = runTest(testDispatcher) {
        val harness = harness(engine = MockEngine { error("No HTTP call expected.") })

        harness.viewModel.onEvent(SellerAuthContract.SellerAuthEvent.ContinueAsGuestClicked)
        harness.viewModel.effects.awaitEffect<SellerAuthContract.SellerAuthEffect.OpenHome>()

        assertEquals(SellerSessionMode.Guest, harness.authRepository.currentSession().mode)
        assertFalse(harness.authRepository.consumeGuestConnectHint())
        assertFalse(harness.analytics.events.any { it.first == AnalyticsEvents.AUTH_ABANDONED })
    }

    private suspend fun harness(engine: MockEngine): TestHarness {
        val analytics = FakeAnalytics()
        val countryStore = OlxCountryStore(InMemoryOlxKeyValueStore(), analytics).apply { save(OlxCountry.UA) }
        val errorParser = OlxRemoteErrorParser(testJson)
        val accountStore = OlxAccountStore(InMemoryOlxKeyValueStore(), testJson)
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
        val sessionStore = OlxAuthSessionStore(InMemoryOlxKeyValueStore(), testJson)
        val authRepository = OlxAuthRepository(
            httpClient = unauthenticatedHttpClient,
            credentialsProvider = TestCredentialsProvider(),
            accountStore = accountStore,
            countryStore = countryStore,
            authSessionStore = sessionStore,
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
        val accountRepository = SellerAccountRepository(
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
            draftsRepository = InMemoryDraftsRepository(),
            generateAdInputStore = GenerateAdInputStore(),
            analyticsConsentRepository = analyticsConsentRepository,
            errorParser = errorParser,
            analytics = analytics,
        )
        val viewModel = SellerAuthViewModel(
            authRepository = authRepository,
            accountRepository = accountRepository,
            analytics = analytics,
            olxCountryStore = countryStore,
        )
        val profileViewModel = ProfileViewModel(
            accountRepository = accountRepository,
            olxCountryStore = countryStore,
            analytics = analytics,
        )
        return TestHarness(viewModel, authRepository, analytics, countryStore, sessionStore, profileViewModel)
    }

    private data class TestHarness(
        val viewModel: SellerAuthViewModel,
        val authRepository: OlxAuthRepository,
        val analytics: FakeAnalytics,
        val countryStore: OlxCountryStore,
        val sessionStore: OlxAuthSessionStore,
        val profileViewModel: ProfileViewModel,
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
        override fun logEvent(name: String, params: Map<String, Any>) {
            events += name to params
        }
        override fun setUserId(userId: String?) {}
        override fun setUserProperty(name: String, value: String?) {}
        override fun recordException(throwable: Throwable, message: String?) {}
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
