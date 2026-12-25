package com.sirelon.sellsnap.features.seller.ad.preview_ad

import com.sirelon.sellsnap.features.seller.ad.AiFilledAttribute
import com.sirelon.sellsnap.features.seller.ad.isOtherBrand
import androidx.compose.runtime.Immutable
import com.sirelon.sellsnap.features.media.SpeechToTextError
import com.sirelon.sellsnap.features.seller.ad.publish_success.PublishSuccessData
import com.sirelon.sellsnap.features.seller.categories.domain.OlxAttribute
import com.sirelon.sellsnap.features.seller.categories.domain.OlxAttributeValue
import com.sirelon.sellsnap.features.seller.categories.domain.OlxCategory
import com.sirelon.sellsnap.features.seller.categories.domain.ValidationError
import com.sirelon.sellsnap.features.seller.currency.domain.OlxCurrency
import com.sirelon.sellsnap.features.seller.location.OlxLocation
import kotlin.jvm.JvmInline

/**
 * The app's own floor for a title, not an OLX limit. OLX publishes no maximum here either: the
 * app sends any longer title and lets OLX's own refusal speak (AGENTS.md rule 4).
 *
 * The partner_api.yaml "Create advert" validation rules say "The title has to be at least 16
 * characters long and cannot be longer than 70 characters" (olx.ua) and "150 characters" (olx.pl,
 * olx.ro, olx.bg, olx.pt), with no minLength/maxLength on the schema. The live sites do not hold
 * to it (public `GET /api/v1/offers`, 2026-11-12): olx.pl offer 1111530813 "Rower" (5 characters,
 * posted 2026-11-11), olx.ua offer 940644326 "Велосипед спорт" (15), and olx.ua titles of 121 and
 * 130 characters. No SellSnap publish has been refused for its title (`ad_publish_failed` reason
 * `validation:title`: 0 of 88 publishes by 2026-11-12). Those offers may come from OLX's own
 * posting form rather than the partner API, so the API limit itself is still unproven (SIR-190).
 */
internal const val TitleMinLength = 10

/**
 * OLX rejects shorter descriptions with "This value is too short. It should have 40 characters or more."
 * (live POST adverts response, olx.ua, 2026-11-09). The partner_api.yaml "Create advert" section
 * says 80; the live server is what publishing has to pass.
 */
internal const val DescriptionMinLength = 40

@Immutable
data class OlxAttributeState(
    val attribute: OlxAttribute,
    val selectedValues: List<OlxAttributeValue> = emptyList(),
    val error: ValidationError? = null,
)

/** The text fields on the preview screen that take dictation (SIR-85). */
enum class DictationField { Title, Description, PolishInstruction }

/** The parts of the listing a regeneration or a polish can rewrite (SIR-86). */
enum class ListingField { Title, Description, Price, Category }

/** Display-only projection of the active OLX account for the "Publish to" row (SIR-83 U6/D2).
 * Deliberately not the internal [com.sirelon.sellsnap.features.seller.auth.data.OlxAccountRecord]
 * itself, so the UI layer only ever sees what it needs to render. */
@Immutable
data class PublishTargetAccount(
    val name: String,
    val avatarUrl: String?,
    val isBusiness: Boolean,
)

/** One row in the publish screen's account-picker sheet (SIR-83 U6). [email] disambiguates two
 * accounts sharing an OLX profile name (PRD §8). [needsReconnect] rows are shown but not
 * selectable here - actually reconnecting (OAuth) is Profile's flow, out of this screen's scope. */
@Immutable
data class PublishAccountPickerItem(
    val localIndex: Int,
    val name: String,
    val email: String,
    val avatarUrl: String?,
    val isBusiness: Boolean,
    val isActive: Boolean,
    val needsReconnect: Boolean,
)

enum class GeneratedContentVote { Up, Down }

interface PreviewAdContract {

    @Immutable
    /**
     * Whether the attribute list for [PreviewAdState.selectedCategory] has actually been fetched.
     *
     * Publish validation iterates [PreviewAdState.attributeItems], so an empty list reports zero
     * errors - while OLX enforces `required` attributes at POST time (`state` and `size` are both
     * required on Moda > Buty damskie, for example). Without this, a category whose attributes
     * failed to load publishes an advert OLX is guaranteed to reject.
     */
    enum class AttributesLoadState { Loading, Loaded, Failed }

    data class PreviewAdState(
        val categoryLabel: String,
        val selectedCategory: OlxCategory? = null,
        val isPublishing: Boolean = false,
        val generationElapsedMs: Long = 0L,
        val isSessionResolved: Boolean = false,
        val price: Float,
        val minPrice: Float,
        val maxPrice: Float,
        val currency: OlxCurrency = OlxCurrency.Default,
        val images: List<String>,
        val location: OlxLocation? = null,
        val locationLoading: Boolean = false,
        val attributeItems: List<OlxAttributeState> = emptyList(),
        val attributesLoadState: AttributesLoadState = AttributesLoadState.Loading,
        val isGuest: Boolean = false,
        // Random id minted per generation (also the draft's key); on the copy events so they join
        // the generation's own events in BigQuery.
        val generationId: String = "",
        // Guest-only extras on the preview: the market's website for pasting by hand, and the
        // one-time "connect OLX" sheet after the third copied listing.
        val openOlxUrl: String = "",
        val showGuestConnectPrompt: Boolean = false,
        // SIR-83: the account new listings will publish to. Shown only when there is a real
        // decision to make - i.e. screenshotMode (placeholder identity) or 2+ connected accounts
        // for the active country - so a single-account seller sees no new UI at all (PRD Q20).
        val targetAccount: PublishTargetAccount? = null,
        val showTargetAccountRow: Boolean = false,
        val accountPickerItems: List<PublishAccountPickerItem> = emptyList(),
        val isRegeneratingDescription: Boolean = false,
        // SIR-86: what the seller asks the polish to change, and whether a polish is in flight.
        // The instruction is cleared once a polish lands.
        val polishInstruction: String = "",
        val isPolishingDescription: Boolean = false,
        // Bumped when the ViewModel sets the price itself (a polish), so the price field, which
        // otherwise keeps its own text, shows the new one.
        val priceRevision: Int = 0,
        // SIR-86: the latest stored OpenAI turn for this listing; Polish and Regenerate chain onto it.
        val conversationResponseId: String? = null,
        // SIR-215: what the attribute fill chose for this listing. A polish that names a
        // different item fills the attributes again and replaces it.
        val aiFilledAttributes: Map<String, AiFilledAttribute> = emptyMap(),
        // SIR-86: the fields the latest regeneration or polish actually changed, for the screen to
        // highlight. The revision moves on with every result, so equal sets still highlight again.
        val changedFields: Set<ListingField> = emptySet(),
        val changedFieldsRevision: Int = 0,
        val regenerationCount: Int = 0,
        val selectedVote: GeneratedContentVote? = null,
        val currentAttemptId: String? = null,
        // SIR-122: whether a removed photo can still be put back at its original position -
        // see PreviewAdEvent.UndoRemoveImage.
        val canUndoRemoveImage: Boolean = false,
        // SIR-219: AI picks the seller answered "Looks right" to, by attribute code.
        val confirmedAiPicks: Set<String> = emptySet(),
    ) {
        /** A regeneration or a polish is rewriting the listing: it is locked and cannot be published. */
        val isUpdatingListing: Boolean get() = isRegeneratingDescription || isPolishingDescription

        /**
         * SIR-219: the attributes the AI filled but was unsure about ([AiFilledAttribute.isUnsure]),
         * still holding the AI's value and not yet confirmed. They never block Publish. An "Other"
         * brand is left out, see [isOtherBrand].
         */
        val aiPicks: List<OlxAttributeState>
            get() = attributeItems.filter { item ->
                val ai = aiFilledAttributes[item.attribute.code] ?: return@filter false
                ai.isUnsure &&
                    !isOtherBrand(attributeCode = item.attribute.code, value = ai.value) &&
                    item.attribute.code !in confirmedAiPicks &&
                    item.selectedValues.singleOrNull()?.code == ai.value.code
            }
    }

    sealed interface PreviewAdEvent {
        data class CategorySelected(val category: OlxCategory) : PreviewAdEvent

        data object OnChangeCategoryClick : PreviewAdEvent

        /** SIR-187: loads the selected category's details again after [AttributesLoadState.Failed]. */
        data object RetryAttributes : PreviewAdEvent
        data object Publish : PreviewAdEvent

        @JvmInline
        value class OnPriceChanged(val price: Float) : PreviewAdEvent

        data object FetchLocation : PreviewAdEvent
        data class LocationSelected(val location: OlxLocation) : PreviewAdEvent
        data object RegenerateDescription : PreviewAdEvent

        data class PolishInstructionChanged(val text: String) : PreviewAdEvent

        /** SIR-86: rewrite the description the way [PreviewAdState.polishInstruction] asks. */
        data object PolishDescription : PreviewAdEvent

        /** SIR-85: the recognizer heard [text] while dictating into [field]. */
        data class TextDictated(val field: DictationField, val text: String) : PreviewAdEvent

        /** SIR-85: dictating into [field] failed. */
        data class DictationFailed(val field: DictationField, val error: SpeechToTextError) : PreviewAdEvent

        data class AttributeValueChanged(
            val attributeCode: String,
            val values: List<OlxAttributeValue>,
        ) : PreviewAdEvent

        /** Seller picked another account from the publish screen's account picker (SIR-83 U6) -
         * switches the active account; the draft is not touched (D2). */
        data class SwitchAccountRequested(val localIndex: Int) : PreviewAdEvent

        /**
         * SIR-122: the seller trims a photo in the publish-confirm sheet, the last screen before
         * `Publish` fires.
         *
         * OLX's photo cap is per category (`photos_limit` on the `Category` schema,
         * `developer.olx.ua/swagger/v2/partner_api.yaml`, `components.schemas.Category`) and isn't
         * knowable until a category is assigned, which happens after photos are picked. This is the
         * seller's manual way to get under a category's real limit before OLX's own
         * `Image error: Image limit exceeded` (400, same spec, Adverts / Create advert section)
         * rejects the whole publish.
         *
         * This handler itself does not stop [PreviewAdState.images] from reaching empty - OLX
         * would accept it (`images` isn't in `POST /adverts`'s required list, and `photos_limit: 0`
         * exists on real categories, e.g. category 1755, an engineering-jobs category). The floor
         * of one photo is a product decision (owner, 2026-09-25), enforced by
         * [com.sirelon.sellsnap.features.seller.ad.preview_ad.ui.PublishConfirmSheet] hiding the
         * remove button on the last remaining photo rather than by refusing the event here.
         */
        data class RemoveImage(val url: String) : PreviewAdEvent

        /**
         * SIR-122: the seller takes back their most recent [RemoveImage], one at a time - each
         * call restores the next-most-recently-removed photo to the index it was removed from.
         */
        data object UndoRemoveImage : PreviewAdEvent

        data class VoteGeneratedContent(val vote: GeneratedContentVote) : PreviewAdEvent

        /**
         * The title or description was copied. Counts this listing once toward the store-review
         * gate, however many times either pill is tapped; the price pill does not send it.
         */
        data object ListingCopied : PreviewAdEvent

        /**
         * The pill's "Copied" feedback has finished and the pill is back to its resting state.
         * This is where the store-review prompt is requested, not at the tap: the tap is the
         * moment the seller is switching to the marketplace app to paste, and a system sheet over
         * the "Copied" confirmation would cover the feedback they just asked for. Waiting out the
         * feedback is the same pattern as the publish success screen, which delays its request
         * until the screen has settled. A seller who leaves within that window is not asked.
         */
        data object CopyFeedbackFinished : PreviewAdEvent

        /** A guest tapped "Open OLX" under the copy hint. */
        data object OpenOlxClicked : PreviewAdEvent

        /** The one-time "connect OLX" sheet closed; [choice] is `connect`, `not_now` or `dismissed`. */
        data class GuestConnectPromptAnswered(val choice: String) : PreviewAdEvent

        /** SIR-201: the seller tapped Reconnect on the [PreviewAdEffect.PublishNeedsReconnect] snackbar. */
        data object ReconnectClicked : PreviewAdEvent

        /** SIR-219: the seller tapped "Looks right" on the AI pick for [attributeCode]. */
        data class AiPickConfirmed(val attributeCode: String) : PreviewAdEvent

        /** SIR-219: the AI pill opened the "Improve the listing" sheet. */
        /** [source]: `ai_pill`, the pill on the photo, or `description_sheet`, the Polish pill in the description sheet. */
        data class ImproveSheetOpened(val source: String) : PreviewAdEvent

        /** SIR-219: the title or description sheet opened for [field]. */
        data class TextEditOpened(val field: ListingField) : PreviewAdEvent

        /** SIR-219: the seller set the price; [input] is `slider` or `typed`. */
        data class PriceEdited(val input: String) : PreviewAdEvent

        /** SIR-219: "Before you publish" shows these problem [types] (snake_case codes). */
        data class ProblemsShown(val types: List<String>) : PreviewAdEvent
    }

    sealed interface PreviewAdEffect {
        data class ShowMessage(val message: String) : PreviewAdEffect
        data object GoToGategoryPicker : PreviewAdEffect
        data class PublishSuccess(val data: PublishSuccessData) : PreviewAdEffect
        /** [untilDismissed] keeps a message the seller has to act on visible until they close it. */
        data class PublishFailure(val message: String, val untilDismissed: Boolean = false) : PreviewAdEffect
        data class NavigateToProfile(val reason: String) : PreviewAdEffect

        /** OLX needs a district for [city]: the screen opens the location picker on its district step. */
        data class PickDistrict(val city: OlxLocation) : PreviewAdEffect

        /** The review gate granted a request: the screen calls the platform requester. */
        data object RequestStoreReview : PreviewAdEffect

        /** D6/A5: the token about to publish did not belong to the account shown on this screen
         * (a missed [com.sirelon.sellsnap.features.seller.profile.data.SellerAccountRepository.setActiveAccount]
         * call site, or a switch mid-flight). Nothing was posted. Distinct from [PublishFailure]
         * so the seller understands this is an account-mismatch, not a generic API error. */
        data class PublishAccountMismatch(val message: String) : PreviewAdEffect

        /** The active account's token is dead (terminal refresh failure surfacing as
         * [com.sirelon.sellsnap.features.seller.auth.domain.OlxApiError.InvalidGrant]/[com.sirelon.sellsnap.features.seller.auth.domain.OlxApiError.InvalidToken]).
         * [actionLabel] names the account so the UI can offer an inline "Reconnect <account>"
         * action that navigates to Profile - it must never auto-launch OAuth from here. */
        data class PublishNeedsReconnect(val message: String, val actionLabel: String) : PreviewAdEffect
    }
}
