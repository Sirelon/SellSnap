package com.sirelon.sellsnap.features.seller.profile.presentation

import com.sirelon.sellsnap.features.seller.auth.presentation.OlxAuthDismissReason
import androidx.lifecycle.viewModelScope
import com.sirelon.sellsnap.analytics.Analytics
import com.sirelon.sellsnap.analytics.reportShownError
import com.sirelon.sellsnap.features.common.presentation.BaseViewModel
import com.sirelon.sellsnap.features.seller.auth.data.OlxAccountRecord
import com.sirelon.sellsnap.features.seller.auth.data.OlxAccountState
import com.sirelon.sellsnap.features.seller.auth.data.OlxCountryStore
import com.sirelon.sellsnap.features.seller.auth.data._currentOlxCountry
import com.sirelon.sellsnap.features.seller.auth.domain.OlxApiException
import com.sirelon.sellsnap.features.seller.auth.domain.analyticsReason
import com.sirelon.sellsnap.features.seller.profile.data.AddAccountFailureReason
import com.sirelon.sellsnap.features.seller.profile.data.AddAccountOutcome
import com.sirelon.sellsnap.features.seller.profile.data.SellerAccountRepository
import com.sirelon.sellsnap.features.seller.profile.presentation.ProfileContract.ProfileEffect
import com.sirelon.sellsnap.features.seller.profile.presentation.ProfileContract.ProfileEvent
import com.sirelon.sellsnap.features.seller.profile.presentation.ProfileContract.ProfileState
import com.sirelon.sellsnap.features.seller.profile.presentation.ProfileContract.SellerAccountUiModel
import com.sirelon.sellsnap.generated.resources.Res
import com.sirelon.sellsnap.generated.resources.error_olx_auth_prepare_failed
import com.sirelon.sellsnap.generated.resources.error_user_profile_fetch_failed
import com.sirelon.sellsnap.generated.resources.profile_olx_account
import com.sirelon.sellsnap.generated.resources.profile_add_account_duplicate_message
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString

class ProfileViewModel(
    private val accountRepository: SellerAccountRepository,
    private val olxCountryStore: OlxCountryStore,
    private val analytics: Analytics,
) : BaseViewModel<ProfileState, ProfileEvent, ProfileEffect>() {

    init {
        setState { it.copy(country = olxCountryStore.current) }

        accountRepository
            .user
            .onEach { user ->
                setState {
                    it.copy(user = user)
                }
            }
            .launchIn(viewModelScope)

        viewModelScope.launch {
            val initialSessionMode = accountRepository.currentSession().mode
            setState { it.copy(sessionMode = initialSessionMode) }
        }
        accountRepository
            .sessionModeFlow
            .onEach { mode ->
                setState { it.copy(sessionMode = mode) }
            }
            .launchIn(viewModelScope)

        // SIR-83: the accounts list for the current OLX country, active account first. Size <= 1
        // keeps ProfileScreen's single-account layout exactly as it renders today (PRD U1 AC).
        accountRepository
            .accountsRecordFlow
            .onEach { record ->
                val countryCode = _currentOlxCountry.code
                val activeIndex = record.activeByCountry[countryCode]
                val countryAccounts = record.accounts
                    .filter { it.countryCode == countryCode }
                    .sortedByDescending { it.localIndex == activeIndex }
                setState {
                    it.copy(
                        accounts = countryAccounts.map { account ->
                            account.toUiModel(isActive = account.localIndex == activeIndex)
                        },
                        canAddAccount = accountRepository.canAddAccount(countryCode),
                    )
                }
            }
            .launchIn(viewModelScope)

        refresh()
    }

    override fun initialState(): ProfileState = ProfileState()

    /**
     * Where this Profile was opened from (`AppKey.Profile.source`), carried onto the add-account
     * events so a "connect OLX" tap on the preview can be told from a login started on the tab.
     * Remembered at launch time: the OLX round-trip comes back through [onCallbackReceived].
     */
    private var entrySource: String? = null
    private var pendingAddAccountSource: String? = null

    // The last login this screen opened, and whether it already asked OLX again by itself.
    private var lastLoginForceReauth: Boolean? = null
    private var resumedAfterClose = false

    fun setEntrySource(source: String?) {
        entrySource = source
    }

    override fun onEvent(event: ProfileEvent) {
        when (event) {
            ProfileEvent.LoginClicked -> startAuthorization(forceReauth = false)
            ProfileEvent.LogoutClicked -> logout()
            is ProfileEvent.LocationSelected -> setState { it.copy(location = event.location) }
            ProfileEvent.RefreshClicked -> refresh()
            is ProfileEvent.SetActiveAccountClicked -> setActiveAccount(event.localIndex)
            is ProfileEvent.ReconnectClicked -> reconnect(event.localIndex)
            ProfileEvent.AddAccountConfirmed -> startAuthorization(forceReauth = true)
            is ProfileEvent.OlxAuthDismissed -> onAuthDismissed(event.reason)
            is ProfileEvent.CountrySelected -> viewModelScope.launch {
                olxCountryStore.save(event.country)
                val location = accountRepository.savedLocation()
                setState { it.copy(country = event.country, location = location) }
            }
        }
    }

    /**
     * Handles the OLX OAuth callback for BOTH add-account and reconnect (D9's rationale: a
     * reconnect is just another add-account attempt that happens to dedupe against an existing
     * localIndex - see [SellerAccountRepository.addAccount]'s doc). Calls [addAccount] directly
     * rather than the back-compat [SellerAccountRepository.completeAuthorization] wrapper so the
     * full [AddAccountOutcome] is available to drive the duplicate-account message (U2) and the
     * failed-authorization sheet (U3).
     */
    fun onCallbackReceived(callbackUrl: String) {
        viewModelScope.launch {
            setState { it.copy(isAuthenticating = true, errorMessage = null) }
            val source = pendingAddAccountSource ?: entrySource ?: SOURCE_PROFILE_TAB
            when (val outcome = accountRepository.addAccount(callbackUrl, source = source)) {
                is AddAccountOutcome.Added -> {
                    setState { it.copy(isAuthenticating = false) }
                }

                is AddAccountOutcome.ReconnectedDuplicate -> {
                    setState { it.copy(isAuthenticating = false) }
                    val accountName = outcome.account.profile?.name?.takeIf { it.isNotBlank() }
                        ?: getString(Res.string.profile_olx_account)
                    postEffect(
                        ProfileEffect.ShowMessage(
                            getString(Res.string.profile_add_account_duplicate_message, accountName),
                        ),
                    )
                }

                is AddAccountOutcome.Failed -> {
                    reportAddAccountFailure(outcome.reason)
                    setState { it.copy(isAuthenticating = false) }
                    postEffect(ProfileEffect.AuthorizationFailed)
                }
            }
        }
    }

    private fun refresh() {
        viewModelScope.launch {
            setState { it.copy(isLoading = true, errorMessage = null) }
            runCatching {
                val profileResult = accountRepository.refreshProfile()
                val location = accountRepository.savedLocation()
                profileResult to location
            }
                .onSuccess { (profileResult, location) ->
                    profileResult.exceptionOrNull()?.let { onProfileFetchFailed(it) }
                    setState {
                        it.copy(
                            isLoading = false,
                            user = profileResult.getOrNull(),
                            location = location,
                        )
                    }
                }
                .onFailure { error ->
                    onProfileFetchFailed(error)
                    setState { it.copy(isLoading = false) }
                }
        }
    }

    /**
     * An expired login (the active account is `NeedsReconnect`, either from before or marked by
     * this very fetch) is not an error to show: its row already carries the "Reconnect" button,
     * and "Couldn't load your profile" on top of it only hides the way back.
     */
    private suspend fun onProfileFetchFailed(error: Throwable) {
        val active = accountRepository.activeAccountSnapshot(_currentOlxCountry.code)
        if (active?.state == OlxAccountState.NeedsReconnect) return
        reportShownError(reason = "profile_fetch_failed", throwable = error)
        showError(getString(Res.string.error_user_profile_fetch_failed))
    }

    /**
     * OLX often fails to send the browser back after a successful login, and asking for the code
     * again then returns it with no password (`.claude/rules/olx-api.md`, owner's iPhone 15,
     * 2026-12-14). So the first close of a guest's "Connect OLX" login asks once more by itself
     * (owner's OK, 2026-12-14), as the first-connect flow does (SellerAuthViewModel). Not for
     * add-account or reconnect: their private session forgets the login when it closes, so a
     * second request would only show the form again.
     */
    private fun onAuthDismissed(reason: OlxAuthDismissReason) {
        val resume = lastLoginForceReauth == false &&
            reason != OlxAuthDismissReason.LaunchFailed &&
            !resumedAfterClose
        if (resume) resumedAfterClose = true
        viewModelScope.launch {
            accountRepository.abandonPendingAuthorization()
            if (resume) startAuthorization(forceReauth = false, resumed = true)
        }
    }

    private fun startAuthorization(forceReauth: Boolean, resumed: Boolean = false) {
        if (!resumed) resumedAfterClose = false
        lastLoginForceReauth = forceReauth
        pendingAddAccountSource = entrySource ?: SOURCE_PROFILE_TAB
        viewModelScope.launch {
            setState { it.copy(isAuthenticating = true, errorMessage = null) }
            runCatching { accountRepository.createAuthorizationRequest(forceReauth) }
                .onSuccess { request ->
                    setState { it.copy(isAuthenticating = false) }
                    postEffect(ProfileEffect.LaunchOlxAuthFlow(request.url, forceReauth))
                }
                .onFailure { error ->
                    reportShownError(reason = "auth_prepare_failed", throwable = error)
                    showError(getString(Res.string.error_olx_auth_prepare_failed))
                    setState { it.copy(isAuthenticating = false) }
                }
        }
    }

    private fun setActiveAccount(localIndex: Int) {
        viewModelScope.launch {
            accountRepository.setActiveAccount(countryCode = _currentOlxCountry.code, localIndex = localIndex)
        }
    }

    /** Reconnect shares the add-account cooldown (country-level only - see the SIR-83 task brief
     * on why a specific [localIndex] is never passed to the cooldown/failure reads) and never
     * auto-retries (PRD U3): if a cooldown from an earlier failure is still in force, this surfaces
     * the same failed-authorization sheet instead of starting a fresh attempt. */
    private fun reconnect(localIndex: Int) {
        val countryCode = _currentOlxCountry.code
        if (accountRepository.remainingCooldownSeconds(localIndex = null, countryCode = countryCode) > 0) {
            // The failure that started the cooldown already recorded its non-fatal.
            reportShownError(reason = "auth_cooldown", recordNonFatal = false)
            postEffect(ProfileEffect.AuthorizationFailed)
            return
        }
        startAuthorization(forceReauth = true)
    }

    private fun logout() {
        viewModelScope.launch {
            accountRepository.logout()
            postEffect(ProfileEffect.NavigateToLanding)
        }
    }

    private fun reportAddAccountFailure(reason: AddAccountFailureReason) {
        when (reason) {
            AddAccountFailureReason.AccountLimitReached ->
                reportShownError(reason = "add_account_failed:account_limit_reached")

            // The repository keeps only the mapped OlxApiError, so the non-fatal is rebuilt from it.
            is AddAccountFailureReason.Authorization -> reportShownError(
                reason = "add_account_failed:${reason.error.analyticsReason}",
                throwable = OlxApiException(reason.error),
            )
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

    private fun showError(message: String) {
        setState { it.copy(errorMessage = message) }
        postEffect(ProfileEffect.ShowMessage(message))
    }
}

private const val AnalyticsScreenCode = "profile"

// `source` on the add-account events when Profile was opened from its own tab (AppKey.Profile.source is null).
private const val SOURCE_PROFILE_TAB = "profile"

private fun OlxAccountRecord.toUiModel(isActive: Boolean): SellerAccountUiModel {
    val snapshot = profile
    return SellerAccountUiModel(
        localIndex = localIndex,
        displayName = snapshot?.name?.takeIf { it.isNotBlank() }.orEmpty(),
        email = snapshot?.email,
        avatarUrl = snapshot?.avatarUrl,
        isBusiness = snapshot?.isBusiness ?: false,
        needsReconnect = state == OlxAccountState.NeedsReconnect,
        isActive = isActive,
    )
}
