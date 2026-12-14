package com.sirelon.sellsnap.features.seller.auth.presentation

/**
 * Which part of the OLX login the in-app web view shows, read from the page's host and path. The
 * Android and iOS web views use it to hold OLX's jump to `/oauth/authorize` after the sign-in, to
 * notice OLX dropping the seller on its home page, and to report where a seller closed the login
 * ([analyticsValue], `page` of `olx_login_web_view_ended`).
 *
 * Inferred: the hosts and paths come from tracing the login in the Android WebView on olx.ro
 * (2026-11-22) and on all six markets up to the sign-in page (2026-11-26); OLX documents none of them.
 */
enum class OlxLoginPage(val analyticsValue: String) {
    /** OLX's sign-in pages: `login.olx.<tld>`, `auth.olx.<tld>` and the account and callback pages around them. */
    SignIn("login"),

    /** `www.olx.<tld>/oauth/authorize`: OLX's permission page, or the step that sends the code to our redirect URI. */
    Authorize("consent"),

    /** OLX's home page: OLX turned down a sign-in that was too fresh and left the seller there. */
    OlxHome("olx_home"),
    ;

    companion object {
        /**
         * The home page, optionally under a language (`www.olx.ua/uk/`) and under `d`, the prefix
         * of OLX's newer site (`www.olx.kz/d/callback/`).
         */
        private val HOME_PATH = Regex("""([a-z]{2}/?)?(d/?)?""")

        fun of(host: String, path: String): OlxLoginPage {
            val trimmed = path.trim('/')
            val onSite = host.startsWith("www.olx.") || host.startsWith("m.olx.")
            return when {
                host.startsWith("www.olx.") && trimmed.endsWith("oauth/authorize") -> Authorize
                onSite && HOME_PATH.matches(trimmed) -> OlxHome
                else -> SignIn
            }
        }
    }
}

/**
 * True when the in-app web view is about to open Google's sign-in, which OLX's login page offers
 * ("Continue with Google"). Google refuses its sign-in in an embedded web view: "Google does not
 * support the use of embedded webviews for sign-in [...] is blocked by Google's OAuth 2.0
 * policies" (developers.google.com/identity/siwg/best-practices, sections "Android
 * implementation" and "iOS implementation"); the seller sees the error `disallowed_useragent`.
 * The web views close and start the same OLX login again in the system browser instead.
 */
internal fun isGoogleSignIn(host: String): Boolean = host == "accounts.google.com"
