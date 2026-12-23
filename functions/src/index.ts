import { initializeApp } from "firebase-admin/app";
import { getAppCheck } from "firebase-admin/app-check";
import { logger } from "firebase-functions";
import { defineSecret } from "firebase-functions/params";
import { onRequest } from "firebase-functions/v2/https";
import { inlinePhotos } from "./inlinePhotos";

initializeApp();

/** Set with `npx firebase-tools functions:secrets:set OPENAI_KEY`; never in the repo or the app. */
const openAiKey = defineSecret("OPENAI_KEY");

const OPENAI_BASE_URL = "https://api.openai.com/v1/";
/**
 * The OpenAI endpoints the app may reach, each with the models it may ask for. Anything else is a
 * 404 or a 400, not a bill.
 * - responses: AD_GENERATION_MODEL_ID (OpenAIClient.kt) and REPLY_SUGGESTIONS_MODEL_ID
 *   (ReplySuggestionsPrompt.kt).
 * - decisions: ATTRIBUTE_FILL_MODEL_ID (OpenAIClient.kt). The Decisions API accepts only
 *   gpt-6-luna (https://developers.openai.com/api/reference/resources/decisions/methods/create).
 */
const ALLOWED_MODELS: Record<string, Set<string>> = {
  responses: new Set(["gpt-6.1-terra", "gpt-5.6-luna"]),
  decisions: new Set(["gpt-6-luna"]),
};
/**
 * Models that installed app versions still request, and the model that serves them instead.
 * OpenAI shuts gpt-4.1 down on 2027-01-14 (https://developers.openai.com/api/docs/deprecations);
 * app versions before SIR-200 send it with `temperature`, which reasoning models refuse.
 */
const REPLACED_MODELS: Record<string, string> = { "gpt-4.1": "gpt-6.1-terra" };
const APP_CHECK_HEADER = "x-firebase-appcheck";
/** Enough for openai-kotlin to keep its 429 back-off and for OpenAI support to trace a call. */
const FORWARDED_RESPONSE_HEADERS = ["content-type", "retry-after", "x-request-id", "openai-processing-ms"];

/** Same envelope OpenAI uses, so the Kotlin client parses proxy errors like upstream ones. */
function openAiError(message: string, code: string) {
  return { error: { message, type: "invalid_request_error", param: null, code } };
}

function usageOf(responseBody: string): unknown {
  try {
    return JSON.parse(responseBody)?.usage ?? null;
  } catch {
    return null;
  }
}

/** OpenAI's reason for refusing a call, without URLs: a photo URL carries its access token. */
function errorOf(responseBody: string): string | null {
  try {
    const message = JSON.parse(responseBody)?.error?.message;
    return typeof message === "string" ? message.replace(/https?:\/\/\S+/g, "<url>").slice(0, 300) : null;
  } catch {
    return null;
  }
}

/**
 * Thin proxy in front of OpenAI's Responses and Decisions APIs. The app never holds the key: it sends a Firebase
 * App Check token instead (composeApp/.../network/OpenAIEndpoint.kt), this function verifies the
 * token, pins the model and forwards the body; only a replaced model (REPLACED_MODELS) and the photo
 * URLs of a decisions call (inlinePhotos.ts) are rewritten. Status and body go back untouched, so
 * the client's retry on 429 (openai-kotlin RetryStrategy) keeps working.
 */
export const openai = onRequest(
  {
    region: "europe-west1",
    secrets: [openAiKey],
    // A listing call takes ~4 s at p50, but the client waits up to 2 min per attempt.
    timeoutSeconds: 180,
    memory: "256MiB",
    cpu: 1,
    // I/O-bound: one instance comfortably holds many in-flight calls. The instance cap is the cost
    // ceiling if a token ever leaks.
    concurrency: 80,
    maxInstances: 5,
    invoker: "public",
  },
  async (req, res) => {
    const endpoint = /^\/(?:v1\/)?(responses|decisions)\/?$/.exec(req.path)?.[1];
    if (req.method !== "POST" || !endpoint) {
      res.status(404).json(openAiError("Not found", "not_found"));
      return;
    }

    const appCheckToken = req.header(APP_CHECK_HEADER);
    if (!appCheckToken) {
      res.status(401).json(openAiError("Missing App Check token", "app_check_missing"));
      return;
    }
    let appId: string;
    try {
      ({ appId } = await getAppCheck().verifyToken(appCheckToken));
    } catch (error) {
      logger.warn("App Check token rejected", { error: String(error) });
      res.status(401).json(openAiError("Invalid App Check token", "app_check_invalid"));
      return;
    }

    const body = req.body;
    if (!body || typeof body !== "object" || Array.isArray(body)) {
      res.status(400).json(openAiError("Body must be a JSON object", "invalid_body"));
      return;
    }
    const requestedModel = body.model;
    const replacement = REPLACED_MODELS[requestedModel];
    if (replacement) {
      body.model = replacement;
      delete body.temperature;
      body.reasoning ??= { effort: "none" };
    }
    if (!ALLOWED_MODELS[endpoint].has(body.model)) {
      res.status(400).json(openAiError(`Model not allowed: ${body.model}`, "model_not_allowed"));
      return;
    }

    const photosStartedAt = Date.now();
    const photos = endpoint === "decisions" ? await inlinePhotos(body) : null;
    const startedAt = Date.now();
    let upstream: Response;
    try {
      upstream = await fetch(OPENAI_BASE_URL + endpoint, {
        method: "POST",
        headers: {
          authorization: `Bearer ${openAiKey.value()}`,
          "content-type": "application/json",
        },
        body: JSON.stringify(body),
      });
    } catch (error) {
      logger.error("OpenAI unreachable", { appId, error: String(error) });
      res.status(502).json(openAiError("OpenAI unreachable", "upstream_unreachable"));
      return;
    }
    const responseBody = await upstream.text();

    logger.info(`openai ${endpoint}`, {
      appId,
      status: upstream.status,
      model: body.model,
      requestedModel,
      durationMs: Date.now() - startedAt,
      usage: usageOf(responseBody),
      ...(photos && { photos, photosMs: startedAt - photosStartedAt }),
      ...(!upstream.ok && { error: errorOf(responseBody) }),
    });

    res.status(upstream.status);
    for (const name of FORWARDED_RESPONSE_HEADERS) {
      const value = upstream.headers.get(name);
      if (value) res.set(name, value);
    }
    res.send(responseBody);
  },
);
