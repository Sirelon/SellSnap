package com.sirelon.sellsnap.features.seller.openai

import com.aallam.openai.api.decision.DecisionAnswer
import com.aallam.openai.api.decision.DecisionValue
import com.aallam.openai.api.exception.OpenAIAPIException
import com.aallam.openai.client.OpenAI
import com.sirelon.sellsnap.features.seller.ad.AiFilledAttribute
import com.aallam.openai.client.OpenAIConfig
import com.aallam.openai.client.RetryStrategy
import com.sirelon.sellsnap.features.seller.categories.domain.AttributeInputType
import com.sirelon.sellsnap.features.seller.categories.domain.AttributeValidationRules
import com.sirelon.sellsnap.features.seller.categories.domain.OlxAttribute
import com.sirelon.sellsnap.features.seller.categories.domain.OlxAttributeValue
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.client.engine.mock.toByteArray
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class AttributeDecisionsTest {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = false
        explicitNulls = false
    }

    private fun attribute(
        code: String,
        type: AttributeInputType = AttributeInputType.SingleSelect,
        values: List<OlxAttributeValue>,
    ) = OlxAttribute(
        code = code,
        label = code.uppercase(),
        unit = "",
        inputType = type,
        validationRules = AttributeValidationRules(
            required = false,
            numeric = false,
            min = null,
            max = null,
            allowMultipleValues = type == AttributeInputType.MultiSelect,
        ),
        allowedValues = values,
    )

    private val state = attribute(
        code = "state",
        values = listOf(OlxAttributeValue("new", "Нове"), OlxAttributeValue("used", "Вживане")),
    )

    @Test
    fun `asks single-select attributes only, with labels and an unknown choice`() {
        val questions = buildAttributeQuestions(
            listOf(
                state,
                attribute("delivery", AttributeInputType.MultiSelect, listOf(OlxAttributeValue("a", "A"))),
                attribute("bdo", AttributeInputType.TextInput, emptyList()),
            ),
        )

        assertEquals(listOf("state"), questions.map { it.question.name })
        assertEquals(listOf("Нове", "Вживане", UNKNOWN_CHOICE), questions.single().question.choices.map { (it.value as DecisionValue.Text).value })
    }

    @Test
    fun `falls back to codes when labels repeat, and skips an attribute that cannot be asked`() {
        val repeated = attribute(
            code = "material",
            values = listOf(OlxAttributeValue("leather", "Шкіра"), OlxAttributeValue("eco_leather", "Шкіра")),
        )
        val unknownCode = attribute(
            code = "odd",
            values = listOf(OlxAttributeValue("Unknown ", "S"), OlxAttributeValue("x", "s ")),
        )
        val tooMany = attribute(
            code = "brand",
            values = (1..255).map { OlxAttributeValue("b$it", "Brand $it") },
        )

        val questions = buildAttributeQuestions(listOf(repeated, unknownCode, tooMany))

        assertEquals(listOf("material"), questions.map { it.question.name })
        assertEquals(listOf("leather", "eco_leather", UNKNOWN_CHOICE), questions.single().question.choices.map { (it.value as DecisionValue.Text).value })
    }

    @Test
    fun `maps a chosen label back to its option and drops unknown, refusals and strangers`() {
        val other = attribute("color", values = listOf(OlxAttributeValue("1", "Чорний"), OlxAttributeValue("2", "Білий")))
        val season = attribute("season", values = listOf(OlxAttributeValue("w", "Зима"), OlxAttributeValue("s", "Літо")))
        val size = attribute("size", values = listOf(OlxAttributeValue("42", "42"), OlxAttributeValue("43", "43")))
        val questions = buildAttributeQuestions(listOf(state, other, season, size))

        val filled = mapAttributeAnswers(
            questions,
            listOf(
                DecisionAnswer.Choice(DecisionValue.Text("Вживане"), confidence = 0.12, probabilities = emptyList(), name = "state"),
                DecisionAnswer.Choice(DecisionValue.Text(UNKNOWN_CHOICE), confidence = 0.9, probabilities = emptyList(), name = "color"),
                DecisionAnswer.Refusal(name = "season"),
                DecisionAnswer.Choice(DecisionValue.Text("44"), confidence = 0.9, probabilities = emptyList(), name = "size"),
            ),
        )

        assertEquals(mapOf("state" to AiFilledAttribute(OlxAttributeValue("used", "Вживане"), confidence = 0.12)), filled)
    }

    @Test
    fun `sends one decisions request with the listing, the note and the photos`() = runTest {
        var path = ""
        var body = JsonObject(emptyMap())
        val engine = MockEngine { request ->
            path = request.url.encodedPath
            body = json.parseToJsonElement(request.body.toByteArray().decodeToString()).jsonObject
            respond(
                content = """{"answers":[{"type":"choice","name":"state","choice":"Нове","confidence":0.97,""" +
                    """"probabilities":[{"value":"Нове","probability":0.97}]}],"model":"gpt-6-luna","usage":{"input_tokens":2257,""" +
                    """"input_tokens_details":{"cached_tokens":0,"cache_write_tokens":1593},"output_tokens":0,""" +
                    """"output_tokens_details":{"reasoning_tokens":0},"total_tokens":2257}}""",
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }
        val client = OpenAIClient(
            openAI = OpenAI(OpenAIConfig(token = "test", engine = engine, retry = RetryStrategy(maxRetries = 0))),
            json = json,
        )

        val filled = client.fillAdditionalInfo(
            attributes = listOf(state),
            title = "Кросівки Puma",
            description = "Нові кросівки.",
            images = listOf("https://example.com/1.jpg", "https://example.com/2.jpg"),
            sellerPrompt = "розмір 42",
        )

        assertEquals("/v1/decisions", path)
        assertEquals(ATTRIBUTE_FILL_MODEL_ID, body["model"]!!.jsonPrimitive.content)
        val content = body["input"]!!.jsonArray.single().jsonObject["content"]!!.jsonArray
        assertEquals(listOf("input_text", "input_text", "input_image", "input_image"), content.map { it.jsonObject["type"]!!.jsonPrimitive.content })
        assertTrue(content[0].jsonObject["text"]!!.jsonPrimitive.content.contains("Кросівки Puma"))
        assertTrue(content[1].jsonObject["text"]!!.jsonPrimitive.content.contains("розмір 42"))
        assertEquals("choice", body["questions"]!!.jsonArray.single().jsonObject["type"]!!.jsonPrimitive.content)
        assertEquals(mapOf("state" to AiFilledAttribute(OlxAttributeValue("new", "Нове"), confidence = 0.97)), filled)
    }

    @Test
    fun `an error answer throws with its status`() = runTest {
        val engine = MockEngine {
            respond("""{"error":{"message":"Not found","type":"invalid_request_error"}}""", HttpStatusCode.NotFound, headersOf(HttpHeaders.ContentType, "application/json"))
        }
        val client = OpenAIClient(
            openAI = OpenAI(OpenAIConfig(token = "test", engine = engine, retry = RetryStrategy(maxRetries = 0))),
            json = json,
        )

        val error = assertFailsWith<OpenAIAPIException> {
            client.fillAdditionalInfo(listOf(state), title = "t", description = "d", images = emptyList(), sellerPrompt = "")
        }
        assertEquals(404, error.statusCode)
    }
}
