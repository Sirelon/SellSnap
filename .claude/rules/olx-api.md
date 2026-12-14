---
paths:
  - "composeApp/src/commonMain/kotlin/**/features/seller/auth/**"
  - "composeApp/src/commonMain/kotlin/**/features/seller/**/data/**"
  - "composeApp/src/commonTest/kotlin/**/features/seller/**"
  - "androidApp/src/main/kotlin/**/MainActivity.kt"
  - "composeApp/src/wasmJsMain/**"
---

# OLX partner API

Every market has its own portal — `developer.olx.pl`, `.ua`, `.pt`, `.ro`, `.bg`, `.kz` — and
they are not equally complete. These six are the only markets with partner-API access
(`developer.olx.kz/docs/faq`, country table, 2026-11-26). olx.uz runs the same API, but
`developer.olx.uz` has no portal, so an app cannot be registered there. Its token endpoint
knows our six apps' client ids but answers `invalid_client` / "Client is not active" for each
(a made-up id gets "The client credentials are invalid"), so uz access is a switch on OLX's
side that only OLX can turn on (2026-11-26). olx.com.br has its own
separate API (`developers.olx.com.br`, SIR-204). olx.ba gives API access only to its PIK shops. PL omits the advert-status definitions and lists 4 of the 11
`Advert.status` values; UA and PT define all 11. Reading one portal and assuming it speaks for
the rest is how this app shipped two wrong status meanings.

- **Treat `developer.olx.ua` as the source of truth.** Ukraine is the primary market, and its
  portal is one of the complete ones.
- **Before relying on any behaviour, check whether the markets differ.** Read UA plus at least
  one other portal for the same endpoint and compare. Where a difference exists, it belongs in
  code as a per-country capability — `OlxCountry.supportsExtendCommand` is the pattern — never as
  a single global assumption. A feature that works in Poland may be refused in Romania.
- Known market differences: the `extend` command, which the specs annotate as unavailable in UA
  and PT; and the response language. OLX answers in the market's default language unless the
  request sends `Accept-Language` (swagger v2, "Language"). `GET /languages` (2026-11-26): kz
  offers `ru` (default) and `kk`, ua offers `uk` (default) and `ru`, the other markets one
  language each. `OlxCountry.apiLanguage` sends `kk` for kz, so category names, attributes and
  values come in Kazakh, never russian. Two data points, not a guarantee that the rest is uniform.
- **Read the yaml itself.** It is at `https://developer.olx.<tld>/swagger/v2/partner_api.yaml`,
  nested `$ref` files resolve against the same path, and plain `curl` gets a CloudFront 403.
  `curl https://r.jina.ai/<url>` returns the whole file - about 145 KB - and from there the schema
  is `grep -n` and `sed -n` like any other file. When r.jina.ai refuses the yaml (422), the
  Wayback raw copy works: `curl -sL "https://web.archive.org/web/2026id_/https://developer.olx.ua/swagger/v2/partner_api.yaml"`. WebFetch and context7 answer in prose: they
  summarize, and the summary is where `location`'s real position, the absence of `ad_delivery`
  from the update schema, and the `value`/`values` split all went missing. Each was five lines of
  yaml and each cost a release.
- A request body this app assembles is pinned by a test against the spec's own example payload -
  `AdvertUpdateBodyTest` is the pattern. A body whose only check is installing on a phone is a
  guess with a delay attached.
- Cite the portal and section in the KDoc next to the code that relies on the fact, and mark
  anything you could not confirm `Inferred:` (rule 3). Do not invent a restriction the API does
  not state (rule 4).
- **Every partner endpoint needs a token, the catalog included.** `categories`, `categories/suggestion`,
  `categories/{id}/attributes` and `currencies` answer 401 with no token (all six markets,
  2026-11-25), so a guest never calls them. `CategoriesRepository` reads with the seller's token
  and falls back to the app's own `client_credentials` token (`createOlxAppHttpClient`) when the
  market has no usable account. That token lives 900 s (86400 s in kz) and has no refresh token.
- **A refresh token dies after a month without use.** It is valid for one month (2592000 s), OLX
  issues a new one each day, and one that goes unused for a month is invalidated: the seller must
  log in again (`developer.olx.ua` swagger v2, `info.description`, "Grant type: refresh_token",
  2026-11-28). Every refresh stores the refresh token it returns. On app start
  `SellerAccountRepository.runKeepAliveRefresh` refreshes each usable account not refreshed for
  20 days; an app that stays closed for a month still loses the login. The spec has no revoke or
  introspect endpoint (same yaml, `paths`), so disconnecting an account only forgets its tokens
  on the device.
- Rate limit: 4500 requests per IP address in 5 minutes; above that the IP is blocked for 30
  minutes and every request returns a 403 page (`developer.olx.pl/docs/faq`, 2026-11-28).
- For live probes without a user account — token minting, routing checks — use
  `.claude/skills/olx-api-verify`. Never attempt an OLX login.

## Auth callback wiring

- **OLX accepts only HTTPS redirect URIs** (`developer.olx.<tld>/docs/faq`, "How do I set or
  change the redirect URI"). With a custom scheme the login silently never returns: the seller
  ends on the OLX account page, and our analytics logs it as `user_cancelled`. The old
  `partner_api.yaml` does not state this rule; the newer `/docs` pages do.
- Redirect URI: `https://sirelon.github.io/SellSnap/olx-callback/` (`docs/olx-callback/`,
  configurable via the `OLX_REDIRECT_URI` BuildKonfig key). The page forwards `code` and `state`
  to `selolxai://olx-auth/callback` (`OlxConfig.appCallbackScheme`), which the app catches. It
  must be registered under "Your apps" on every market's developer portal; a market without it
  rejects the login.
- **On phones the login runs in the system browser**: a Custom Tab on Android and an
  `ASWebAuthenticationSession` on iOS (`OlxExternalAuthLauncher.android.kt`, `.ios.kt`). RFC 8252
  ("OAuth 2.0 for Native Apps") section 8.12: "native apps MUST NOT use embedded user-agents to
  perform authorization requests". OLX documents only this browser flow (swagger v2,
  `info.description`, "Grant type: authorization_code"). Never put the OLX login in a WebView:
  - Google refuses its sign-in inside any embedded web view ("Google does not support the use of
    embedded webviews for sign-in", developers.google.com/identity/siwg/best-practices), and
    OLX's login page offers "Continue with Google".
  - OLX's bot check answered a WebView with a desktop user agent with "Access is temporarily
    restricted / You have been blocked" as soon as the login page opened (olx.ua and olx.ro,
    2026-12-14), while plain Chrome from the same IP got the form.
- **OLX's own app claims `www.olx.<tld>`** as a verified App Link (`/.well-known/assetlinks.json`,
  `handle_all_urls`; iOS `apple-app-site-association`, `paths: ["*"]`), and the sign-in returns
  through `www.olx.<tld>` before the redirect to our callback. A Custom Tab without a session
  hands that redirect to the OLX app and the seller never comes back (2026-12-14, a phone with
  the OLX app). The Android launcher binds the Custom Tabs service and launches with that session
  and `setSendToExternalDefaultHandlerEnabled(false)`; `getPackageName` finds no browser on
  API 30+ without the `CustomTabsService` `<queries>` entry in the manifest.
- **OLX's sign-in lives on `auth.olx.<tld>`.** A phone's `/oauth/authorize` goes straight to
  `auth.olx.<tld>/u/login/identifier` (olx.ua and olx.ro in Chrome on Android, 2026-12-14); the
  page itself says the sign-in link changed. The `m.olx.<tld>` sign-in that once returned to
  `/oauth/authorize` too early (olx.ro, 2026-11-22) is no longer on the path.
- OLX's bot check blocks a form filled in from the emulator: `adb input` and Maestro `inputText`
  into the e-mail field, even one character at a time, got the same page right after submit, in
  plain Chrome too (olx.kz 2026-11-24, olx.ua 2026-12-14). A full login is checked by a person on
  a phone.
- **Per market (2026-11-22):** pt reaches OLX's redirect check and stops at "The redirect URI
  provided is missing or does not match" until the HTTPS URI is on the pt portal. bg:
  `/oauth/authorize` checked `login.olx.bg` silently, and that page said the login moved to the
  home page; recheck bg against `auth.olx.bg`.
- Android — `MainActivity.publishOlxCallback(intent)` reads `intent.data` and forwards the URL to `OlxAuthCallbackBridge.publishCallback(url)`. The intent filter must match the configured scheme; verify `androidApp/.../AndroidManifest.xml` whenever the scheme changes.
- Web (Wasm) — `composeApp/src/wasmJsMain/.../main.kt` checks `window.location` for `code=` / `error=` query parameters before mounting Compose, then calls `OlxAuthCallbackBridge.publishCallback`.
- The bridge is a global object (`OlxAuthCallbackBridge`); listeners are collected from both the seller landing and seller profile flows.
