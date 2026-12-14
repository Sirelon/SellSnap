package com.sirelon.sellsnap.features.seller.auth.presentation

import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.sirelon.sellsnap.features.seller.auth.data.OlxAuthCallbackBridge

/**
 * The OLX login in a Custom Tab, the system browser that RFC 8252 ("OAuth 2.0 for Native Apps",
 * section 8.12) requires instead of an embedded web view. OLX documents only the browser flow:
 * the seller opens `/oauth/authorize`, signs in on OLX's page and returns to the HTTPS
 * `redirect_uri` with a code (`developer.olx.ua` swagger v2, `info.description`, "Grant type:
 * authorization_code"). OLX's own sign-in methods, Google and Apple included, work here: Google
 * refuses its sign-in inside an embedded web view
 * (developers.google.com/identity/siwg/best-practices, "Android implementation").
 *
 * Force-relogin for add-account/reconnect (D5): a Custom Tabs *ephemeral* session shares no
 * cookies or storage with the browser, so OLX always serves a real login form - the direct
 * Android equivalent of iOS's `prefersEphemeralWebBrowserSession`, and TRD's preferred outcome
 * (keeps the system browser, no WebView, no security-posture sign-off needed).
 * https://developer.chrome.com/docs/android/custom-tabs/guide-ephemeral-tab
 *
 * Requires `androidx.browser:browser` 1.9.0+. No runtime support check: an unrecognised Custom
 * Tabs extra is simply ignored by providers that don't understand it, so a provider that doesn't
 * support ephemeral browsing just falls back to a normal tab on its own - nothing to branch on
 * here. If that happens, the seller may land back on the already-connected account, but
 * SellerAccountRepository.addAccount's dedupe now handles that gracefully (a precise "already
 * connected as X" message, never a duplicate entry).
 *
 * [onDismissed] fires when the seller comes back from the tab without finishing the login.
 * `launchUrl` reports nothing when the tab closes, so [OlxAuthReturnTracker] infers it from the
 * app resuming with no new OLX callback (SIR-123).
 *
 * A device with no app that can show a web page makes `launchUrl` throw
 * ActivityNotFoundException (SIR-206); that is reported as [OlxAuthDismissReason.LaunchFailed].
 */
@Composable
actual fun rememberOlxAuthLauncher(
    forceReauth: Boolean,
    onDismissed: (OlxAuthDismissReason) -> Unit,
): (String) -> Unit {
    val context = LocalContext.current
    val tracker = remember { OlxAuthReturnTracker { OlxAuthCallbackBridge.publishedCount } }
    val currentOnDismissed by rememberUpdatedState(onDismissed)

    LifecycleResumeEffect(tracker) {
        if (tracker.onResumed()) currentOnDismissed(OlxAuthDismissReason.UserCancelled)
        onPauseOrDispose { }
    }

    return remember(context, forceReauth, tracker) {
        { url: String ->
            val intent = CustomTabsIntent.Builder()
                .setShowTitle(true)
                .setEphemeralBrowsingEnabled(forceReauth)
                .build()
            try {
                intent.launchUrl(context, Uri.parse(url))
                tracker.onLaunched()
            } catch (_: ActivityNotFoundException) {
                currentOnDismissed(OlxAuthDismissReason.LaunchFailed)
            }
        }
    }
}
