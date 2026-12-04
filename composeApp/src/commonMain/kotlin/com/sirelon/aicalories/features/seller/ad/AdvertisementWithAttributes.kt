package com.sirelon.sellsnap.features.seller.ad

import androidx.compose.runtime.Immutable
import com.sirelon.sellsnap.features.seller.categories.domain.OlxAttributeValue
import kotlinx.serialization.Serializable

@Immutable
@Serializable
data class AdvertisementWithAttributes(
    val advertisement: Advertisement,
    val filledAttributes: Map<String, List<OlxAttributeValue>>,
    val sellerPrompt: String = "",
    val generationSessionId: String? = null,
    val lastAttemptId: String? = null,
    /**
     * The price the seller set in the preview. Null until they have: [Advertisement.suggestedPrice]
     * stays the model's number, which `AdvertOutcomeStore.recordPublished` compares against the
     * published price. Defaulted so stored drafts and saved navigation keys without it still decode.
     */
    val sellerPrice: Float? = null,
    /**
     * The OLX category the seller has in the preview, once one is selected there. Null means the
     * preview suggests one from the title on open, as it does for a fresh generation.
     */
    val selectedCategoryId: Int? = null,
    /**
     * The `external_id` a publish attempt for this listing already sent to OLX, if one left the
     * device. A reopened draft carries it so the next Publish asks OLX before posting again - see
     * `PreviewAdViewModel.postAdvertIdempotently`.
     */
    val publishExternalId: String? = null,
    /**
     * SIR-86: the id of the latest stored OpenAI turn for this listing - the listing turn, or the
     * last polish or regeneration. Polish and Regenerate continue that conversation instead of
     * sending the photos again. Null for listings saved before it existed.
     */
    val conversationResponseId: String? = null,
    /**
     * SIR-215: what the attribute fill chose, by attribute code, kept apart from
     * [filledAttributes], which a draft overwrites with the seller's edits. `ad_attribute_ai_outcome`
     * compares the published values against it. Defaulted so stored drafts and saved navigation
     * keys without it still decode; empty there, as for a guest listing.
     */
    val aiFilledAttributes: Map<String, AiFilledAttribute> = emptyMap(),
)

/**
 * SIR-216 sets this from `ad_attribute_ai_outcome` data: a fill below it is an "AI pick" the preview
 * asks the seller to look at (SIR-219). At 0 no fill is below it, so the preview shows no AI picks.
 */
internal const val AiPickConfidenceThreshold = 0.0

/**
 * SIR-215: one value the attribute fill chose, with the Decisions API's [confidence] in it (0 to 1).
 */
@Immutable
@Serializable
data class AiFilledAttribute(
    val value: OlxAttributeValue,
    val confidence: Double,
) {
    /** SIR-219: the preview shows this value as an "AI pick" for the seller to look at. */
    val isUnsure: Boolean get() = confidence < AiPickConfidenceThreshold
}