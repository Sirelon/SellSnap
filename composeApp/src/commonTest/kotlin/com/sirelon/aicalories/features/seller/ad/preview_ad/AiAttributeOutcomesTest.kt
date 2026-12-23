package com.sirelon.sellsnap.features.seller.ad.preview_ad

import com.sirelon.sellsnap.features.seller.ad.AiFilledAttribute
import com.sirelon.sellsnap.features.seller.ad.AiPickConfidenceThreshold
import com.sirelon.sellsnap.features.seller.ad.isOtherBrand
import com.sirelon.sellsnap.features.seller.categories.domain.AttributeInputType
import com.sirelon.sellsnap.features.seller.categories.domain.AttributeValidationRules
import com.sirelon.sellsnap.features.seller.categories.domain.OlxAttribute
import com.sirelon.sellsnap.features.seller.categories.domain.OlxAttributeValue
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AiAttributeOutcomesTest {

    private fun item(code: String, vararg selected: OlxAttributeValue) = OlxAttributeState(
        attribute = OlxAttribute(
            code = code,
            label = code,
            unit = "",
            inputType = AttributeInputType.SingleSelect,
            validationRules = AttributeValidationRules(required = false, numeric = false, min = null, max = null, allowMultipleValues = false),
            allowedValues = emptyList(),
        ),
        selectedValues = selected.toList(),
    )

    private val used = OlxAttributeValue("used", "Used")
    private val new = OlxAttributeValue("new", "New")
    private val nike = OlxAttributeValue("nike", "Nike")
    private val size42 = OlxAttributeValue("42", "42")

    @Test
    fun `one entry per AI-filled attribute of the published category`() {
        val outcomes = aiAttributeOutcomes(
            attributeItems = listOf(item("state", new), item("brand", nike), item("size"), item("color", used)),
            aiFilled = mapOf(
                "state" to AiFilledAttribute(used, confidence = 0.4321),
                "brand" to AiFilledAttribute(nike, confidence = 0.99),
                "size" to AiFilledAttribute(size42, confidence = 0.12),
                // Not in the published category: not reported.
                "season" to AiFilledAttribute(OlxAttributeValue("w", "Winter"), confidence = 0.7),
            ),
        )

        assertEquals(
            listOf(
                mapOf("attribute" to "state", "confidence" to 0.43, "outcome" to "changed", "ai_value" to "used", "final_value" to "new"),
                mapOf("attribute" to "brand", "confidence" to 0.99, "outcome" to "kept", "ai_value" to "nike", "final_value" to "nike"),
                mapOf("attribute" to "size", "confidence" to 0.12, "outcome" to "emptied", "ai_value" to "42", "final_value" to ""),
            ),
            outcomes,
        )
    }

    @Test
    fun `AI picks are the unsure fills still holding the AI's value and not confirmed`() {
        val state = PreviewAdContract.PreviewAdState(
            categoryLabel = "",
            price = 100f,
            minPrice = 50f,
            maxPrice = 200f,
            images = emptyList(),
            attributeItems = listOf(item("state", used), item("brand", nike), item("size", size42), item("color", new)),
            aiFilledAttributes = mapOf(
                "state" to AiFilledAttribute(used, confidence = 0.58),
                "brand" to AiFilledAttribute(nike, confidence = AiPickConfidenceThreshold),
                "size" to AiFilledAttribute(size42, confidence = 0.12),
                // The seller picked another value.
                "color" to AiFilledAttribute(used, confidence = 0.1),
            ),
            confirmedAiPicks = setOf("size"),
        )

        assertEquals(listOf("state"), state.aiPicks.map { it.attribute.code })
    }

    @Test
    fun `the Other option of a brand attribute is not an AI pick`() {
        fun isOther(code: String, label: String) = isOtherBrand(code, OlxAttributeValue(code = "x", label = label))

        assertTrue(isOther("brand", "Інший"))
        assertTrue(isOther("mobile_phone_manufacturer", "Інша марка"))
        assertTrue(isOther("fashionbrand", "Pozostałe"))
        assertTrue(isOther("marca", "Outras Marcas"))
        assertTrue(isOther("marca", "Alte marci"))
        assertTrue(isOther("fashionbrand", "Други"))
        assertTrue(isOther("tv_manufacturers", "Басқа марка"))

        assertFalse(isOther("size", "Pozostałe"), "only a brand's Other is expected")
        assertFalse(isOther("brand", "Altea"))
        assertFalse(isOther("brand", "InnovaGoods"))

        val otherBrand = OlxAttributeValue("others", "Pozostałe")
        val state = PreviewAdContract.PreviewAdState(
            categoryLabel = "",
            price = 100f,
            minPrice = 50f,
            maxPrice = 200f,
            images = emptyList(),
            attributeItems = listOf(item("fashionbrand", otherBrand), item("size", otherBrand)),
            aiFilledAttributes = mapOf(
                "fashionbrand" to AiFilledAttribute(otherBrand, confidence = 0.3),
                "size" to AiFilledAttribute(otherBrand, confidence = 0.26),
            ),
        )
        assertEquals(listOf("size"), state.aiPicks.map { it.attribute.code })
    }
}
