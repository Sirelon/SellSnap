package com.sirelon.sellsnap.features.seller.auth.presentation

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.net.Uri
import androidx.browser.customtabs.CustomTabsClient
import androidx.browser.customtabs.CustomTabsIntent
import androidx.browser.customtabs.CustomTabsServiceConnection
import androidx.browser.customtabs.CustomTabsSession
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
 * The tab keeps every redirect after the first page to itself. OLX's own app claims `www.olx.<tld>`
 * as a verified App Link (`https://www.olx.ua/.well-known/assetlinks.json`, `pl.tablica` and the
 * other OLX packages, `handle_all_urls`), and the sign-in on `auth.olx.<tld>` returns through
 * `www.olx.<tld>` before OLX redirects to our `redirect_uri`. A Custom Tab launched without a
 * session hands such a redirect to the installed OLX app, so the seller lands in OLX and never
 * comes back. "By default, Custom Tabs opens links in the respective Android application if
 * installed. However, once a CustomTabsServiceConnection has been established, this behavior
 * stops working and all URLs open in Custom Tabs instead"
 * (developer.chrome.com/docs/android/custom-tabs/guide-warmup-prefetch, "Open links in Android
 * apps"); `setSendToExternalDefaultHandlerEnabled` controls exactly these redirects
 * (`CustomTabsIntent.Builder` reference, androidx.browser 1.7.0). So the launcher binds the
 * browser's Custom Tabs service while it is on screen, and launches the tab with that session and
 * sending to external apps off. With no service to bind, the tab opens without a session.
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

    var session by remember { mutableStateOf<CustomTabsSession?>(null) }
    DisposableEffect(context) {
        val appContext = context.applicationContext
        val connection = object : CustomTabsServiceConnection() {
            override fun onCustomTabsServiceConnected(name: ComponentName, client: CustomTabsClient) {
                client.warmup(0)
                session = client.newSession(null)
            }

            override fun onServiceDisconnected(name: ComponentName) {
                session = null
            }
        }
        val bound = CustomTabsClient.getPackageName(appContext, null)
            ?.let { CustomTabsClient.bindCustomTabsService(appContext, it, connection) } == true
        onDispose {
            session = null
            if (bound) appContext.unbindService(connection)
        }
    }

    return remember(context, forceReauth, tracker) {
        { url: String ->
            val builder = session?.let { CustomTabsIntent.Builder(it) } ?: CustomTabsIntent.Builder()
            val intent = builder
                .setShowTitle(true)
                .setSendToExternalDefaultHandlerEnabled(false)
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
