package com.sirelon.sellsnap.analytics

object AnalyticsEvents {
    const val AUTH_STARTED = "auth_started"
    const val AUTH_COMPLETED = "auth_completed"

    /**
     * `reason` is OLX's OAuth error code from the redirect when it sent one (`access_denied`,
     * `server_error`, ...), otherwise the `OlxApiError` mapping (`missing_code`, `invalid_state`,
     * `invalid_grant`, `network_failure`, ...), `prepare_failed` when building the authorization
     * request threw, or `unknown`. `country` is the OLX market the seller chose.
     */
    const val AUTH_FAILED = "auth_failed"

    /**
     * The OLX login closed without a callback - never fired for a real auth failure. For the
     * first-connect flow it is the terminal event against `auth_started`. Add-account/reconnect
     * logs this too, but against its own `account_add_started` rather than `auth_started`, since
     * that flow never logs the latter.
     *
     * `reason` is `user_cancelled` (iOS: `ASWebAuthenticationSession` reports
     * `ASWebAuthenticationSessionErrorCodeCanceledLogin`; Android: the app resumed after the login
     * tab with no OLX callback, see OlxAuthReturnTracker), `system_cancelled` (iOS: any other
     * `ASWebAuthenticationSession` error; either platform: the process was killed with the login
     * open, reported on the next start with `interrupted` = "true" and no duration) or
     * `launch_failed` (iOS: the session never presented). `country` is the OLX market the seller
     * chose. `duration_ms` is present only in the first-connect flow (time since `auth_started`).
     */
    const val AUTH_ABANDONED = "auth_abandoned"

    /**
     * The in-app OLX login web view (Android WebView, iOS WKWebView) closed, in every flow: first
     * connect, add account and reconnect. `outcome` is `callback` (OLX sent the seller back with a
     * result, which `auth_completed` or `auth_failed` follows), `closed` (the seller closed it,
     * which `auth_abandoned` follows) or `system_browser` (the seller chose Google's sign-in, which
     * Google blocks in a web view, so the login restarts in the system browser, whose own
     * `auth_*` events follow). `page` is where the seller was (OlxLoginPage): `login` (OLX's
     * sign-in pages), `consent` (OLX's permission page), `olx_home` (OLX left the seller on its
     * home page), `waiting` (the app's spinner while it holds the request to OLX) or `loading`
     * (no page had opened). `waits` (Int) is how often the app held or repeated that request,
     * `country` the OLX market. SIR-203: answers where sellers stop and whether the wait helps.
     */
    const val OLX_LOGIN_WEB_VIEW_ENDED = "olx_login_web_view_ended"

    /**
     * The seller answered the sheet shown after closing the OLX login in the first-connect flow
     * (OlxLoginClosedSheet). `choice` is `try_again` (opens the login again), `guest` or `not_now`
     * (the button, a swipe or back: the seller stays on the country picker). `country` is the
     * OLX market.
     */
    const val OLX_LOGIN_CLOSED_CHOICE = "olx_login_closed_choice"

    const val ONBOARDING_COMPLETED = "onboarding_completed"

    // `generation_id` - a random UUID minted per generation, also the draft's key (SIR-133) - is
    // on every generation, copy, vote, regenerate, polish and publish event, so the listing's
    // whole life joins in BigQuery. It identifies nothing about the seller or the item.
    const val AD_GENERATION_STARTED = "ad_generation_started"

    /**
     * Carries `duration_ms` (whole attempt), `photo_count`, and, once their stage finished,
     * `upload_ms`, `upload_bytes` (bytes actually sent, measured after any photo prep),
     * `model_ms` and - logged-in flow only - `attributes_ms` (category suggestion + attribute
     * fetch + fill). SIR-121: rebuilding "where does the time go" from event timestamps and
     * storage metadata is what these params replace.
     *
     * Also `retry_count` (Int, 0 or 1): 1 when the model call was repeated once after a timeout,
     * a lost connection or an empty answer. A run that succeeded with `retry_count` 1 is a seller
     * the retry saved.
     *
     * SIR-215, logged-in flow only: `attribute_count` (Int, the attributes of the suggested
     * category), `attributes_asked` (Int, the single-select ones the attribute fill asked about;
     * the others are left to the seller), `attributes_filled` (Int, how many it answered) and
     * `attribute_fill_failed` (Boolean, the fill call failed and the seller got the listing with
     * every attribute empty).
     */
    const val AD_GENERATION_SUCCEEDED = "ad_generation_succeeded"

    /** Same stage params as [AD_GENERATION_SUCCEEDED] (including `retry_count`), plus `reason`.
     * Only the stages that finished before the failure are present. `reason` is one of
     * `unsupported_category`, `photo_upload`, `empty_output` (no title or price, after the retry), `incomplete_ad`
     * (no description), `timeout`, `openai_error`, `http_<status>` (the proxy or OpenAI answered
     * an error; `http_401` is a missing or rejected App Check token), `network` (connection lost
     * or refused) or `other:<ExceptionClass>`. */
    const val AD_GENERATION_FAILED = "ad_generation_failed"

    // The model read the photos and declined to write a listing. Deliberately not
    // AD_GENERATION_FAILED: nothing broke, and the seller has a fix to hand.
    const val AD_GENERATION_PHOTOS_UNUSABLE = "ad_generation_photos_unusable"

    /**
     * A generation that ended without reaching any of the outcomes above - the seller left the
     * screen, or the process went down, while it was still running. It exists so that every
     * `ad_generation_started` has exactly one terminal event against it: before, an abandoned run
     * was indistinguishable from an event that simply never arrived.
     *
     * `completed_steps` says how far it got (0 uploading, 1 uploaded, 2 model answered), and
     * `duration_ms` how long the seller waited before giving up. `trigger` is `cancel` (Cancel
     * button or system Back on the processing screen) or `left` (navigated away, or the process
     * went down). Carries the same stage params as [AD_GENERATION_SUCCEEDED] (SIR-121), limited
     * to whichever stages finished.
     */
    const val AD_GENERATION_ABANDONED = "ad_generation_abandoned"

    const val PHOTO_UPLOAD_FAILED = "photo_upload_failed"

    const val AD_PUBLISH_STARTED = "ad_publish_started"

    /**
     * SIR-118: also carries `status` - the freshly-published advert's `AdvertStatus` collapsed to
     * `new` / `active` / `limited` / `other` (see `PreviewAdViewModel.publishStatusBucket`). A
     * publish landing as `limited` (needs a paid OLX package) is otherwise indistinguishable here
     * from one that landed clean.
     */
    const val AD_PUBLISH_SUCCEEDED = "ad_publish_succeeded"

    /**
     * SIR-215: logged right after [AD_PUBLISH_SUCCEEDED], once per published attribute the AI
     * attribute fill had filled. Answers how often the seller corrects the fill, for which
     * attribute, category and market, and at what confidence (SIR-216 sets its threshold from it).
     * `generation_id`; `country` (OLX market code); `category_id` (Int, the published category);
     * `attribute` (OLX attribute code); `confidence` (Double 0-1, 2 decimals); `outcome` (`kept`,
     * `changed` or `emptied`); `ai_value` and `final_value` (OLX option codes, never seller text;
     * `final_value` is empty when emptied). Not logged for a draft saved before SIR-215.
     */
    const val AD_ATTRIBUTE_AI_OUTCOME = "ad_attribute_ai_outcome"

    /**
     * A publish that did not end in a live advert. `account_index` is the account it was sent
     * from. `reason` is `validation:<field>` for a field OLX refused, `network` when OLX never
     * answered, an OLX auth code such as `invalid_token`, `unknown:http_<status>` for any other OLX
     * answer (a `2xx` status there means OLX answered but the reply could not be read), or the
     * exception class name for anything that never reached OLX.
     */
    const val AD_PUBLISH_FAILED = "ad_publish_failed"

    /**
     * A POST whose advert was found already live on OLX under our `external_id`, so no second
     * advert was created. `stage` says which check caught it: `before_retry` (the seller tapped
     * Publish again after an earlier attempt left the device) or `after_failure` (the POST itself
     * reported a transport failure). A rising count here is the duplicate-listing bug being
     * prevented, not a regression.
     */
    const val AD_PUBLISH_RECONCILED = "ad_publish_reconciled"

    /**
     * SIR-118: logged once per preview, the first time a logged-in seller's category attributes
     * reach `AttributesLoadState.Loaded` - earlier than that, an empty `attributeItems` list would
     * undercount. Carries `error_count` (the same validation-error count `PreviewAdScreen` shows
     * the seller) and `missing_required` (comma-joined codes of the required attributes still
     * empty, truncated to Firebase's 100-character string-value limit). Codes only, never titles,
     * prices or ids: the preview asking for a field the AI left empty is one of the three
     * explanations for a seller who stops publishing without a single failed-publish event.
     */
    const val AD_PREVIEW_ATTRIBUTES_LOADED = "ad_preview_attributes_loaded"

    /**
     * SIR-187: the seller tapped Retry on the preview's failed-details card, logged once the
     * reload ends. `result` is `success` (the details loaded and publishing can go on) or `failed`
     * (the card shows again). The count of events is the count of taps that finished; a high
     * `failed` share means a retry does not help and the failure is not a weak connection.
     */
    const val AD_PREVIEW_ATTRIBUTES_RETRY = "ad_preview_attributes_retry"

    // Multi-account (SIR-83). No event may carry an email, OLX user id, account name, or token -
    // only localIndex/counts, per PRD §11. First-connect lands through the same addAccount path as
    // add-account/reconnect, so a seller's first login fires account_add_started/completed/failed
    // (with existing_account_count = 0) alongside auth_started/completed/failed. Count a login
    // funnel in one family; summing both double-counts first-connect. `source` on the add
    // events says where the attempt began: `landing` (first connect), `profile` (the tab),
    // `preview_cta`, `preview_prompt` (the guest nudge sheet), `publish_contact`,
    // `publish_reconnect`, `my_ads_reconnect`, `generate_reconnect` - see AppKey.Profile.
    const val ACCOUNT_SWITCHED = "account_switched"
    const val ACCOUNT_ADD_STARTED = "account_add_started"
    const val ACCOUNT_ADD_COMPLETED = "account_add_completed"
    const val ACCOUNT_ADD_FAILED = "account_add_failed"
    const val ACCOUNT_DISCONNECTED = "account_disconnected"
    const val ACCOUNT_TOKEN_EXPIRED_UNUSED = "account_token_expired_unused"

    /**
     * SIR-201: an offer to reconnect the active account, whose OLX connection expired, was shown.
     * `source`: `generate` - the card on the generate screen, once per screen instance; `publish` -
     * the snackbar after a publish the expired connection refused, each time. The funnel goes on
     * with [RECONNECT_PROMPT_TAPPED], then account_add_started/completed with `source`
     * `generate_reconnect` or `publish_reconnect`.
     */
    const val RECONNECT_PROMPT_SHOWN = "reconnect_prompt_shown"

    /** SIR-201: the seller tapped the offer [RECONNECT_PROMPT_SHOWN] counts; same `source`. Opens Profile. */
    const val RECONNECT_PROMPT_TAPPED = "reconnect_prompt_tapped"

    // Fired by PreviewAdViewModel.publishAdvert() when the token about to be used does not
    // belong to the account named on the preview row (D6/A5) - the primary defence for G4
    // (publishing to the wrong OLX account). Must be zero in the wild.
    const val PUBLISH_ACCOUNT_MISMATCH_ABORTED = "publish_account_mismatch_aborted"

    // Every regenerate and polish event carries `source`: `improve_sheet`, the "Improve the
    // listing" sheet behind the AI pill on the preview photo (SIR-219). Older builds sent none.
    const val AD_DESCRIPTION_REGENERATE_STARTED = "ad_description_regenerate_started"
    const val AD_DESCRIPTION_REGENERATE_SUCCEEDED = "ad_description_regenerate_succeeded"
    const val AD_DESCRIPTION_REGENERATE_FAILED = "ad_description_regenerate_failed"

    // SIR-86. Carries no instruction text. SUCCEEDED carries `same_item`, `price_was_hand_set`
    // (the price the polish replaced differed from the AI's) and `price_change_pct`.
    const val AD_DESCRIPTION_POLISH_STARTED = "ad_description_polish_started"
    const val AD_DESCRIPTION_POLISH_SUCCEEDED = "ad_description_polish_succeeded"
    const val AD_DESCRIPTION_POLISH_FAILED = "ad_description_polish_failed"

    // SIR-86: the seller changed the price a polish set, once per polish. Carries
    // `price_was_hand_set_before_polish` and `change_pct`. Many of these with the flag "true" mean
    // sellers want a price they set by hand kept through a polish.
    const val AD_PRICE_EDITED_AFTER_POLISH = "ad_price_edited_after_polish"

    // SIR-85: one event per recognized phrase. Carries `field` (title | description | polish_instruction | ai_hint),
    // never the text.
    const val AD_TEXT_DICTATED = "ad_text_dictated"

    const val AD_GENERATED_CONTENT_VOTED = "ad_generated_content_voted"

    // Carries `field` (title | description | price | published_url), never the copied text itself.
    // For a guest - who cannot publish and copies the fields into OLX by hand - this is the only
    // success signal the funnel has. On the preview it also carries `source` (SIR-219): `dock`, the
    // guest's copy buttons at the bottom, or `card`, the Copy pill on a field.
    const val AD_CONTENT_COPIED = "ad_content_copied"

    // SIR-219, the preview screen. Each carries `generation_id`.

    /**
     * The "Improve the listing" sheet opened. Is it used, and from where? `source`: `ai_pill`, the
     * pill on the preview photo, or `description_sheet`, the Polish pill in the description sheet.
     */
    const val AD_IMPROVE_SHEET_OPENED = "ad_improve_sheet_opened"

    /**
     * The first attribute list of a preview held AI picks: values the AI filled but was unsure
     * about. Once per preview, only when `count` (Int, the number of picks) is above 0.
     */
    const val AD_AI_PICK_SHOWN = "ad_ai_pick_shown"

    /**
     * The seller answered an AI pick. `attribute` (OLX attribute code); `answer` (`looks_right`,
     * or `changed` when they picked another value); `confidence_bucket` (see [AD_ATTRIBUTE_CHANGED]).
     * Sets where the SIR-216 threshold should sit.
     */
    const val AD_AI_PICK_ANSWERED = "ad_ai_pick_answered"

    /**
     * "Before you publish" showed problems a type of which this preview had not shown before.
     * `types`: comma-joined, sorted codes of every problem on screen: `title`, `description`,
     * `category`, `location`, `details_failed` (the category's attributes did not load), and
     * `attribute_missing:<code>` or `attribute_invalid:<code>` per OLX attribute.
     */
    const val AD_PREVIEW_PROBLEMS_SHOWN = "ad_preview_problems_shown"

    /** The seller set the price, once per `input` per preview: `slider` or `typed`. */
    const val AD_PRICE_EDITED = "ad_price_edited"

    /** The seller picked a category in the category picker. `category_id` (Int). */
    const val AD_CATEGORY_CHANGED = "ad_category_changed"

    /**
     * The seller set an attribute, once per attribute per preview. `attribute` (OLX attribute
     * code); `confidence_bucket`: `none` when the AI did not fill it, else the AI's confidence as
     * `lt_50`, `50_69`, `70_89` or `90_plus` (percent).
     */
    const val AD_ATTRIBUTE_CHANGED = "ad_attribute_changed"

    /** The seller picked a location in the location picker. No other params. */
    const val AD_LOCATION_CHANGED = "ad_location_changed"

    /** The title or description edit sheet opened. `field`: `title` or `description`. */
    const val AD_TEXT_EDIT_OPENED = "ad_text_edit_opened"

    // Drafts (SIR-133). `field` is title | description | price, never the text itself - same rule
    // as AD_CONTENT_COPIED. Kept separate from that event so copies that skipped a regeneration
    // can be counted against ad_generation_started.
    const val DRAFT_COPIED = "draft_copied"

    /** A draft was tapped and the preview reopened for it. `source` is generate | drafts: the
     * generate screen's section or the Drafts screen. */
    const val DRAFT_OPENED = "draft_opened"

    /** A draft was removed on the Drafts screen. No params. */
    const val DRAFT_REMOVED = "draft_removed"

    /**
     * A guest who had copied three generated listings out by hand, in a returning session, was
     * shown the one-time "connect OLX" sheet on the preview (ReviewPromptCoordinator
     * .shouldNudgeGuestToConnect). Once per install. Carries `generation_id`.
     */
    const val GUEST_CONNECT_PROMPT_SHOWN = "guest_connect_prompt_shown"

    /** `choice` is `connect` | `not_now` | `dismissed` (swiped away). Carries `generation_id`. */
    const val GUEST_CONNECT_PROMPT_ANSWERED = "guest_connect_prompt_answered"

    /** A guest tapped "Open OLX" in the copy dock on the preview. Carries `generation_id`. */
    const val GUEST_OPEN_OLX_TAPPED = "guest_open_olx_tapped"

    /**
     * User property: OLX accounts connected on this device, "0" for a guest. Set whenever the
     * account list changes and when guest mode is entered, so guests are segmentable from the
     * first session rather than only after a connect.
     */
    const val USER_PROPERTY_CONNECTED_ACCOUNT_COUNT = "connected_account_count"

    /**
     * User property: which screen runs the OLX login on Android and iOS, `in_app` (WebView /
     * WKWebView) or `system_browser` (Custom Tab / ASWebAuthenticationSession). Set when the app
     * first reads the Firestore switch `config/olx_login` (OlxLoginModeRepository), so
     * `auth_started` → `auth_completed` can be compared per mode.
     */
    const val USER_PROPERTY_OLX_LOGIN_MODE = "olx_login_mode"

    // Which button the seller pressed on the "close this listing?" sheet, as `choice`
    // (stay | leave | dismissed - swiped away or system back, which keeps editing like stay).
    // Leaving keeps the draft in Drafts. The sheet's own screen_view only says it
    // was shown; without this, a seller who backs out and keeps editing is indistinguishable from
    // one who closes the listing.
    const val AD_DRAFT_EXIT_CHOICE = "ad_draft_exit_choice"

    // Ad lifecycle (SIR-106). Buckets and enums only: no prices in absolute terms, no advert
    // ids, no titles. Account identity is the localIndex convention, never anything identifying.

    /** `action` (deactivate | activate | delete | extend | edit), `from_status`,
     * `result` (success | rejected | failed | partial). `rejected` is OLX refusing the action for
     * this advert's state and is the health signal for the status-to-action mapping in
     * `availableActions` - a pattern of it against one status means a seller is being offered a
     * button that cannot work. `partial` is only ever a delete whose deactivate half landed and
     * whose delete half did not. */
    const val ADVERT_ACTION = "advert_action"

    /** The one that matters: `price_delta_percent_bucket` is the gap between what the AI
     * suggested and what the item actually went for. Aggregated by category and country, it is a
     * direct read on whether the price suggestions are any good, which nothing else measures.
     * Also carries `days_live_bucket` and `had_price_entered`. */
    const val ADVERT_SOLD = "advert_sold"

    /** The other half of the outcome picture - carries `days_live_bucket` only. */
    const val ADVERT_CLOSED_UNSOLD = "advert_closed_unsold"

    /** `advert_views_bucket`, `had_zero_views`. Whether the diagnostic numbers get looked at. */
    const val ADVERT_STATISTICS_VIEWED = "advert_statistics_viewed"

    /** `fields_changed` (count), `was_price_only`. Answers whether a price-only quick edit is the
     * right primary path. */
    const val ADVERT_EDITED = "advert_edited"

    // Store-review prompt. The native APIs report nothing back - not whether the sheet was shown,
    // not whether a rating was left - so `requested` is the furthest this can ever be tracked, and
    // the skip `reason` histogram is the only way to tell a gate that is working from one that has
    // silently starved. Cross-check the actual counts in App Store Connect / Play Console.

    /**
     * Carries `trigger` (`publish` | `copied_listing`), `returning_session`, and the Int count the
     * trigger was judged on: `publish_count` for `publish`, `copied_listing_count` for `copied_listing`.
     */
    const val REVIEW_PROMPT_REQUESTED = "review_prompt_requested"

    /**
     * Carries `trigger` (`publish` | `copied_listing`) and `reason` - see ReviewPromptSkipReason:
     * `too_few_publishes` and `install_session` for `publish`, `too_few_copied_listings` for
     * `copied_listing`, and `recent_error`, `whats_new`, `announcement`, `notification_prompt`, `cooldown` for either.
     */
    const val REVIEW_PROMPT_SKIPPED = "review_prompt_skipped"

    /**
     * The one-time notifications sheet was answered. Carries `choice` (`enable` | `not_now`; a
     * swipe or back counts as `not_now`) and, only for `enable`, the Boolean `granted` the OS
     * reported.
     */
    const val NOTIFICATION_PROMPT_ANSWERED = "notification_prompt_answered"

    /**
     * A Firestore announcement opened as the launch dialog. `announcement_id` is the Firestore
     * document id, which the owner names. `gate` is the Boolean "the store or link button is the
     * only exit" (non-dismissible with a link), which is how a version is forced to update:
     * gate events per day count the sellers still on a blocked version. `link_type` is the
     * button's kind: `store`, `url`, `in_app`, or `none` when the dialog has no button;
     * `destination` is sent only for `in_app`, as in [DEEP_LINK_OPENED].
     */
    const val ANNOUNCEMENT_SHOWN = "announcement_shown"

    /**
     * The announcement's link button was tapped. `announcement_id` as in [ANNOUNCEMENT_SHOWN];
     * `link_type` is `store` (this platform's store page), `url` (an https link) or `in_app` (a
     * screen of the app); `destination` is sent only for `in_app`, as in [DEEP_LINK_OPENED].
     * Against [ANNOUNCEMENT_SHOWN] with `gate` true, it says how many blocked sellers went to
     * update.
     */
    const val ANNOUNCEMENT_LINK_TAPPED = "announcement_link_tapped"

    /**
     * An in-app `sellsnap://` link opened its screen. `destination` is `account` | `my_ads` |
     * `messages` | `generate`. `source` is `announcement` (a dialog button), `push` (a
     * notification tap) or `external` (the OS handed the link to the app). A link that arrives
     * during onboarding or on the landing screen fires this only when the seller reaches the main
     * flow and it opens.
     */
    const val DEEP_LINK_OPENED = "deep_link_opened"

    /**
     * The seller was shown an error. Logged only through `reportShownError`, which also records the
     * Crashlytics non-fatal. `screen` is a snake_case screen code (`preview_ad`, `generate_ad`,
     * `my_adverts`, ...) and `reason` a stable code, optionally `kind:detail` - an OLX validation
     * refusal carries the rejected field, `validation:district_id`. Both are capped at 100
     * characters. Logged in addition to any feature event such as `ad_publish_failed`.
     */
    const val ERROR_SHOWN = "error_shown"

    // Messages (SIR-92, buyer conversations). Counts are banded by
    // `MessagesAnalyticsBuckets.count` (0, 1, 2_5, 6_10, 11_25, 26_50, gt_50). No event carries
    // message text, a thread id, a buyer id, an advert id or a title. Failed loads are not here:
    // they are `error_shown` with `screen` `messages` or `conversation`. Screen views of both
    // screens are automatic.

    /**
     * The Messages tab was opened: once per tab visit, on the first time its screen is in the
     * foreground (coming back from a conversation or from the background does not log it again).
     * `badge_unread_bucket` is the unread total the tab badge showed at that moment, so it answers
     * whether the badge pulls sellers in. It is "0" when the badge had not loaded yet.
     */
    const val MESSAGES_OPENED = "messages_opened"

    /**
     * An account's list loaded for the first time in a visit and its listing lookups settled:
     * once per account page, never on a poll, a refresh or a later page. This is the success
     * outcome of the list; a failure is `error_shown`. Params: `account_index` (localIndex),
     * `account_count` (accounts connected in the country), `thread_count_bucket` (seller-side
     * threads on the first page), `unread_count_bucket` (their unread messages),
     * `buyer_side_count_bucket` (threads hidden because the account is the buyer on them),
     * `inactive_listing_count_bucket` (threads whose advert is known and not `active`) and
     * `deleted_listing_count_bucket` (threads whose advert OLX answered 404 for).
     */
    const val MESSAGES_LIST_LOADED = "messages_list_loaded"

    /**
     * A "Load more" tap on the list, logged when its request ends. `page` is the page asked for
     * (Int, 1 is the second page) and `result` is `threads` (at least one new thread was added),
     * `empty` (OLX answered, nothing new for the seller) or `failed`. A tap whose request is
     * cancelled by leaving the screen logs nothing.
     */
    const val MESSAGES_LOAD_MORE = "messages_load_more"

    /**
     * The seller tapped a thread row. `layout` is `single_pane` (the conversation covers the
     * list) or `two_pane` (beside it). `account_count` is the accounts connected in the country,
     * `is_active_account` (Boolean) whether the thread's account is the active one, `had_unread`
     * (Boolean) whether the row had unread messages and `listing_state` the advert's state:
     * `deleted`, `unknown` or an OLX status code (`active`, `removed_by_user`, ...).
     * `has_price_floor` (Boolean) is whether this device kept a lowest price for the advert, the
     * one the conversation header shows the seller. `floor_gap_bucket` is sent only with a floor
     * and a published price: how far that price is above the floor, in percent of the floor
     * (`0` at or below it, `1_10`, `11_25`, `26_50`, `gt_50`). No price or id leaves the device.
     * It is the denominator for `messages_conversation_action`.
     */
    const val MESSAGES_CONVERSATION_OPENED = "messages_conversation_opened"

    /**
     * A conversation's messages loaded for the first time: once per opened conversation, never
     * on a poll. The success outcome; a failure is `error_shown`. `message_count_bucket` and
     * `has_sent_message` (Boolean: the seller has already written in this thread).
     */
    const val MESSAGES_CONVERSATION_LOADED = "messages_conversation_loaded"

    /**
     * The seller tapped an action in a conversation. `action` is `reply_on_olx` (the top-bar
     * link to OLX's own messages page, beside the in-app reply), `open_listing` (the header) or
     * `mark_as_read` (the top bar action, offered while the thread has unread messages, and sent
     * by itself once a reply is accepted on a thread that is still unread). Also
     * `listing_state` (as for `messages_conversation_opened`), `had_unread` (Boolean, the row had
     * unread messages when it was opened) and `seconds_since_open_bucket` (0_5, 6_30, 31_120,
     * gt_120) from opening the conversation to the tap. `mark_as_read` also carries `result`:
     * `success` (OLX accepted the command) or `failed`, and `trigger`: `tap` (the seller's button;
     * a failure is shown as a snackbar and also logged as `error_shown`) or `send` (the reply
     * that was just accepted; a failure is shown to nobody and only recorded as a non-fatal).
     * Count taps with `trigger = tap`; `send` events are not taps. The other actions have no
     * `result` or `trigger`.
     */
    const val MESSAGES_CONVERSATION_ACTION = "messages_conversation_action"

    /**
     * A reply the seller sent from a conversation (SIR-95), logged when OLX answers. `source` is
     * where the text came from: `typed`, `suggestion` (an AI suggestion sent with one tap, SIR-96)
     * or `edited_suggestion` (a suggestion put into the field, then sent from it). With either
     * suggestion source, `suggestion_index` is the row's position (0 = first); with
     * `edited_suggestion`, `suggestion_edited` (Boolean) says whether the seller changed the text
     * before sending. A Retry keeps the source of the reply it sends again. `result` is `success` (OLX accepted it) or `failed` (the bubble shows Retry; also
     * `error_shown` with reason `send_failed:<cause>`, except for an account that needs a
     * reconnect). `is_retry` (Boolean) is true for a Retry tap on a failed reply. `layout` is
     * `single_pane` or `two_pane`, and `account_count` the accounts connected in the country, as
     * for `messages_conversation_opened`. `had_scam_warning` (Boolean, SIR-176) is true when the
     * conversation showed at least one scam warning at the moment of sending: compared with
     * `messages_scam_warning_shown`, it says whether sellers still reply after a warning. No
     * text, length or id.
     */
    const val MESSAGE_SENT = "message_sent"

    /**
     * A conversation showed the "Possible scam" warning on at least one buyer message (SIR-176).
     * Logged once per opened conversation, at the first load that has a flagged message; polls
     * and later flagged messages never log it again. `signals` is the codes of the signals that
     * matched across the flagged messages, sorted and comma-joined: `card_request`,
     * `fake_olx_delivery`, `messenger_link`, `olx_lookalike_link`, `short_link`.
     * `flagged_count_bucket` is the number of flagged messages, banded by
     * `MessagesAnalyticsBuckets.count`. It is the denominator for `had_scam_warning` on
     * `message_sent`, and the sample for judging the rules: a high rate on ordinary threads means
     * the rules are too loose. No text, no thread, advert or buyer id.
     */
    const val MESSAGES_SCAM_WARNING_SHOWN = "messages_scam_warning_shown"

    // AI reply suggestions in a conversation (SIR-96). No event carries suggestion or buyer text,
    // an id or a price.

    /**
     * The seller tapped "Suggest replies" and a model call starts; a tap that shows the
     * suggestions already kept for the same buyer message calls nothing and logs nothing. Each
     * one ends in `suggestions_shown` or `suggestions_failed`, except when a newer message
     * arrives, or the seller sends a reply, before the answer: that answer is dropped unlogged. `layout` is `single_pane` or
     * `two_pane`; `has_listing_text` (Boolean) is true when the advert's description or
     * attributes reached the prompt (false for a deleted advert or a failed read: the title and
     * the conversation only); `has_price_floor` (Boolean) is true when a usable floor was
     * available: the seller's private lowest price exists and is below the asking price, so it
     * went into the prompt and the price guard. False when none was kept, or when it is at or
     * above the asking price (then the prompt holds the asking price and the price guard
     * drops any reply below it).
     */
    const val SUGGESTIONS_REQUESTED = "suggestions_requested"

    /**
     * Suggestions appeared above the reply field. `count` (1-3) is how many; `latency_ms_bucket`
     * is the time from the tap (`lt_1000`, `1000_2000`, `2000_4000`, `4000_8000`, `gt_8000`);
     * `dropped_below_floor` is how many the price-floor guard removed; `needs_review_count` how
     * many the model marked for review (they go into the field instead of being sent);
     * `prompt_version` and `model` name the prompt and model that wrote them.
     */
    const val SUGGESTIONS_SHOWN = "suggestions_shown"

    /**
     * A suggestion request ended with nothing to show; the seller sees no error and the button
     * comes back. `reason`: `timeout` (no answer within 15 s), `openai_<status>` (OpenAI or the
     * proxy answered with an HTTP error, e.g. `openai_500`), `network` (no answer could be read),
     * `parse` (the answer was not the expected JSON) or `empty` (no usable reply was left; then
     * `dropped_below_floor` says how many the price-floor guard removed). `latency_ms_bucket` as
     * for `suggestions_shown`. Also recorded as a Crashlytics non-fatal.
     */
    const val SUGGESTIONS_FAILED = "suggestions_failed"

    /**
     * The seller tapped a suggestion that was not sent but put into the reply field to review.
     * `suggestion_index` is the row's position (0 = first); `reason` is always `needs_review`
     * (the model marked it: delivery, payment, a meeting or contact details). Every other
     * suggestion is shown in full and sent by the tap.
     */
    const val SUGGESTION_INSERTED = "suggestion_inserted"

    /** The seller hid the suggestions with their close icon. `count` is how many were showing. */
    const val SUGGESTIONS_DISMISSED = "suggestions_dismissed"

    // My Ads (SIR-162).

    /**
     * The seller tapped the unread-messages marker on a My Ads row, which opens the Messages tab.
     * `unread_bucket` is the unread total the marker showed, banded by
     * `MessagesAnalyticsBuckets.count` (1, 2_5, 6_10, 11_25, 26_50, gt_50). Compared with
     * `messages_opened` it answers whether the marker pulls sellers into their conversations. No
     * advert id, title or message text.
     */
    const val MY_ADS_UNREAD_MARKER_TAPPED = "my_ads_unread_marker_tapped"
}
