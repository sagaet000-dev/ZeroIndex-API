// Zero Index API Core Engine
// Supports BOTH:
// 1) Statically configured ZERO_INDEX_API_KEYS (e.g. zi_live_...)
// 2) Dynamically issued stateless HMAC-SHA256 keys (zi_live_<keyId>.<sig>) minted via POST /v1/keys/issue
//    so keys created inside the Zero Index Android app work immediately on any website or app.

import { buildServerSystemPrompt, resolveModeFromModel } from "../systemPrompt.js";

function constantTimeEquals(a, b) {
  if (typeof a !== "string" || typeof b !== "string") return false;
  if (a.length !== b.length) return false;
  let diff = 0;
  for (let i = 0; i < a.length; i++) {
    diff |= a.charCodeAt(i) ^ b.charCodeAt(i);
  }
  return diff === 0;
}

function toHex(bytes) {
  return Array.from(bytes)
    .map((b) => b.toString(16).padStart(2, "0"))
    .join("");
}

async function hmacSha256Hex(secret, message) {
  const encoder = new TextEncoder();
  const key = await crypto.subtle.importKey(
    "raw",
    encoder.encode(secret),
    { name: "HMAC", hash: "SHA-256" },
    false,
    ["sign"]
  );
  const sigBuffer = await crypto.subtle.sign("HMAC", key, encoder.encode(message));
  return toHex(new Uint8Array(sigBuffer)).slice(0, 32);
}

function getSigningSecret(env) {
  return String(
    env.ZERO_INDEX_SIGNING_SECRET ||
      env.ZERO_INDEX_API_KEYS ||
      env.ZERO_INDEX_CLIENT_TOKEN ||
      ""
  ).trim();
}

export async function issueSignedZeroIndexKey(env, { label = "App Key", model = "zero-index-1" } = {}) {
  const secret = getSigningSecret(env);
  if (!secret) {
    const err = new Error("Sunucuda ZERO_INDEX_SIGNING_SECRET tanımlı değil.");
    err.status = 500;
    throw err;
  }

  const randomBytes = new Uint8Array(8);
  crypto.getRandomValues(randomBytes);
  const keyId = toHex(randomBytes);
  const sig = await hmacSha256Hex(secret, `zi_live_${keyId}`);
  const apiKey = `zi_live_${keyId}.${sig}`;

  return {
    id: keyId,
    label: String(label || "App Key").slice(0, 48),
    model: String(model || "zero-index-1"),
    api_key: apiKey,
    created_at: new Date().toISOString()
  };
}

export function extractZeroIndexKey(headers = {}) {
  const getHeader = (name) => {
    if (typeof headers.get === "function") {
      return headers.get(name) || "";
    }
    const key = Object.keys(headers).find((k) => k.toLowerCase() === name.toLowerCase());
    return key ? String(headers[key] || "") : "";
  };

  const auth = getHeader("authorization").trim();
  if (auth.toLowerCase().startsWith("bearer ")) {
    return auth.slice(7).trim();
  }
  return (getHeader("x-zero-index-token") || getHeader("x-api-key")).trim();
}

export function getAllowedKeys(env) {
  const multi = String(env.ZERO_INDEX_API_KEYS || "")
    .split(",")
    .map((k) => k.trim())
    .filter(Boolean);
  const single = String(env.ZERO_INDEX_CLIENT_TOKEN || "").trim();
  if (single && !multi.includes(single)) {
    multi.push(single);
  }
  return multi;
}

function getRevokedKeyIds(env) {
  return new Set(
    String(env.REVOKED_KEY_IDS || "")
      .split(",")
      .map((id) => id.trim())
      .filter(Boolean)
  );
}

export async function verifyZeroIndexApiKey(headers, env) {
  const allowedKeys = getAllowedKeys(env);
  const signingSecret = getSigningSecret(env);

  if (allowedKeys.length === 0 && !signingSecret) {
    return {
      ok: false,
      status: 500,
      error: "Zero Index API sunucusunda ZERO_INDEX_SIGNING_SECRET veya ZERO_INDEX_API_KEYS tanımlı değil."
    };
  }

  const provided = extractZeroIndexKey(headers);
  if (!provided) {
    return {
      ok: false,
      status: 401,
      error: "Zero Index API anahtarı eksik. Header: Authorization: Bearer zi_live_..."
    };
  }

  // 1) Check static keys from environment
  if (allowedKeys.some((key) => constantTimeEquals(provided, key))) {
    return { ok: true, keyType: "static" };
  }

  // 2) Check stateless HMAC-signed keys minted by the Zero Index Android Developer Portal
  const signedMatch = provided.match(/^zi_live_([a-f0-9]{16})\.([a-f0-9]{32})$/);
  if (signedMatch && signingSecret) {
    const [, keyId, providedSig] = signedMatch;
    if (getRevokedKeyIds(env).has(keyId)) {
      return {
        ok: false,
        status: 401,
        error: "Bu Zero Index API anahtarı iptal edilmiş."
      };
    }
    const expectedSig = await hmacSha256Hex(signingSecret, `zi_live_${keyId}`);
    if (constantTimeEquals(providedSig, expectedSig)) {
      return { ok: true, keyType: "issued", keyId };
    }
  }

  return {
    ok: false,
    status: 401,
    error: "Geçersiz Zero Index API anahtarı."
  };
}

async function callUpstream({ apiKey, model, systemPrompt, contents, temperature, maxTokens }) {
  const url = `https://generativelanguage.googleapis.com/v1beta/models/${encodeURIComponent(model)}:generateContent`;
  const generationConfig = {};
  if (typeof temperature === "number") generationConfig.temperature = temperature;
  if (typeof maxTokens === "number") generationConfig.maxOutputTokens = maxTokens;

  const response = await fetch(url, {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      "x-goog-api-key": apiKey
    },
    body: JSON.stringify({
      system_instruction: { parts: [{ text: systemPrompt }] },
      contents,
      ...(Object.keys(generationConfig).length > 0 ? { generationConfig } : {})
    })
  });

  if (!response.ok) {
    const status = response.status;
    const error = new Error(`Upstream status ${status}`);
    error.status = status;
    throw error;
  }

  const payload = await response.json();
  const reply =
    payload?.candidates?.[0]?.content?.parts
      ?.map((p) => p.text || "")
      .join("")
      .trim() || "";

  const usageMeta = payload?.usageMetadata || {};
  return {
    reply,
    usage: {
      prompt_tokens: usageMeta.promptTokenCount || 0,
      completion_tokens: usageMeta.candidatesTokenCount || 0,
      total_tokens: usageMeta.totalTokenCount || 0
    }
  };
}

export async function runZeroIndexInference({
  env,
  mode,
  modelId,
  contents,
  temperature,
  maxTokens
}) {
  const apiKey = env.UPSTREAM_API_KEY;
  if (!apiKey) {
    const err = new Error("Zero Index Engine sunucu yapılandırması eksik.");
    err.status = 500;
    throw err;
  }

  const resolvedMode = resolveModeFromModel(modelId, mode);
  const systemPrompt = buildServerSystemPrompt(resolvedMode);
  const primaryModel = env.UPSTREAM_MODEL || "gemini-4-neon";
  const fallbackModel = env.UPSTREAM_FALLBACK_MODEL || "gemini-3.5-flash-lite";

  try {
    return await callUpstream({
      apiKey,
      model: primaryModel,
      systemPrompt,
      contents,
      temperature,
      maxTokens
    });
  } catch (primaryErr) {
    const transient = [408, 429, 500, 502, 503, 504].includes(primaryErr.status);
    if (!transient || fallbackModel === primaryModel) {
      throw primaryErr;
    }
    return await callUpstream({
      apiKey,
      model: fallbackModel,
      systemPrompt,
      contents,
      temperature,
      maxTokens
    });
  }
}

export function normalizeNativeContents({ history = [], message = "", imageBase64, imageMimeType }) {
  const normalizedHistory = Array.isArray(history)
    ? history.slice(-24).map((turn) => ({
        role: turn.role === "model" || turn.role === "assistant" ? "model" : "user",
        parts: [{ text: String(turn.content || "") }]
      }))
    : [];

  const userParts = [];
  if (imageBase64) {
    userParts.push({
      inline_data: {
        mime_type: imageMimeType || "image/jpeg",
        data: String(imageBase64)
      }
    });
  }
  userParts.push({ text: String(message || "Bu görseli incele.") });

  return [...normalizedHistory, { role: "user", parts: userParts }];
}

export function normalizeOpenAiMessages(messages = []) {
  if (!Array.isArray(messages)) return [];
  const contents = [];

  for (const msg of messages.slice(-24)) {
    if (!msg || msg.role === "system") {
      continue;
    }
    const role = msg.role === "assistant" || msg.role === "model" ? "model" : "user";
    const parts = [];

    if (typeof msg.content === "string") {
      if (msg.content.trim()) parts.push({ text: msg.content });
    } else if (Array.isArray(msg.content)) {
      for (const item of msg.content) {
        if (item?.type === "text" && item.text) {
          parts.push({ text: String(item.text) });
        } else if (item?.type === "image_url" && item.image_url?.url) {
          const urlStr = String(item.image_url.url);
          const match = urlStr.match(/^data:([^;]+);base64,(.+)$/);
          if (match) {
            parts.push({ inline_data: { mime_type: match[1], data: match[2] } });
          }
        }
      }
    }

    if (parts.length > 0) {
      contents.push({ role, parts });
    }
  }
  return contents;
}

export function mapPublicError(err) {
  const status = err?.status || 500;
  if (status === 429 || status === 503) {
    return {
      status: 429,
      body: {
        error: {
          message: "Zero Index Engine şu an yoğun veya kullanım limitine ulaşıldı. Lütfen kısa süre bekleyip tekrar deneyin.",
          type: "rate_limit_error"
        }
      }
    };
  }
  if (status === 400 || status === 401) {
    return {
      status,
      body: {
        error: {
          message: err.message || "Geçersiz Zero Index API isteği.",
          type: "invalid_request_error"
        }
      }
    };
  }
  return {
    status: 502,
    body: {
      error: {
        message: "Zero Index Engine geçici olarak yanıt veremedi. Lütfen tekrar deneyin.",
        type: "engine_error"
      }
    }
  };
}
