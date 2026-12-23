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
 * SIR-216: a fill below this is an "AI pick" the preview asks the seller to look at (SIR-219). Set
 * from the bench in `research/DECISIONS-API-attribute-fill.md`: its two wrong fills came at 0.12 and
 * 0.58. Right answers fall below it too (0.2, 0.35 and 0.43 there), and a needless look costs the
 * seller one tap or none. Tune it from `ad_attribute_ai_outcome` once sellers have changed fills.
 */
internal const val AiPickConfidenceThreshold = 0.6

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

/**
 * SIR-216: whether [value] is the "Other" option of a brand attribute. The AI picks it when OLX does
 * not list the brand, always with a low confidence: 16 of the bench's 32 fills below 0.6, 15 of them
 * right, so asking about it would only teach the seller to ignore AI picks. Other attributes keep
 * their "Other" (the bench has an unsure size of "Pozostałe").
 *
 * Source: OLX partner API `GET /categories/{id}/attributes`, UA, PL, PT, RO, BG and KZ, read live on
 * 2026-12-24. The option's code differs by market and category (`other`, `others`, `outras-marcas`,
 * `drugoi`, `2110`), so this goes by the label. Not every category was read: an unknown spelling
 * only shows a pick that was not needed.
 */
internal fun isOtherBrand(attributeCode: String, value: OlxAttributeValue): Boolean =
    BrandAttributeCodeParts.any { it in attributeCode.lowercase() } &&
        // The whole first word: a prefix would also catch brands such as Altea or InnovaGoods.
        value.label.trim().lowercase().substringBefore(' ') in OtherOptionFirstWords

private val BrandAttributeCodeParts = listOf("brand", "brend", "marca", "marka", "manufacturer")

private val OtherOptionFirstWords = setOf(
    "other",
    "інший", "інша", "інше",
    "pozostałe", "inny", "inna", "inne",
    "outras", "outros", "outra", "outro",
    "alte", "alta", "altul", "altele",
    "други", "друго", "друг",
    "басқа", "басқасы",
)
