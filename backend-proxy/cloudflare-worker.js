// Cloudflare Workers Edge Deployment for Zero Index API
import { ZERO_INDEX_MODELS } from "./systemPrompt.js";
import {
  issueSignedZeroIndexKey,
  mapPublicError,
  normalizeNativeContents,
  normalizeOpenAiMessages,
  runZeroIndexInference,
  verifyZeroIndexApiKey
} from "./lib/engine.js";

const CORS_HEADERS = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Methods": "GET, POST, OPTIONS",
  "Access-Control-Allow-Headers": "Content-Type, Authorization, x-zero-index-token, x-api-key"
};

function jsonResponse(data, status = 200) {
  return new Response(JSON.stringify(data), {
    status,
    headers: {
      "Content-Type": "application/json",
      ...CORS_HEADERS
    }
  });
}

export default {
  async fetch(request, env) {
    if (request.method === "OPTIONS") {
      return new Response(null, { status: 204, headers: CORS_HEADERS });
    }

    const url = new URL(request.url);
    const path = url.pathname;

    if (request.method === "GET" && path === "/health") {
      return jsonResponse({
        status: "ok",
        engine: "Zero Index Engine",
        developer: "Aras Yorguner",
        endpoints: ["/v1/keys/issue", "/v1/models", "/v1/chat", "/v1/chat/completions", "/api/chat"]
      });
    }

    if (request.method === "POST" && path === "/v1/keys/issue") {
      try {
        const body = await request.json().catch(() => ({}));
        const issued = await issueSignedZeroIndexKey(env, {
          label: body?.label,
          model: body?.model
        });
        return jsonResponse(issued, 201);
      } catch (err) {
        const mapped = mapPublicError(err);
        return jsonResponse(mapped.body, mapped.status);
      }
    }

    const auth = await verifyZeroIndexApiKey(request.headers, env);
    if (!auth.ok) {
      return jsonResponse(
        { error: { message: auth.error, type: "authentication_error" } },
        auth.status
      );
    }

    if (request.method === "GET" && path === "/v1/models") {
      const created = Math.floor(Date.now() / 1000);
      return jsonResponse({
        object: "list",
        data: ZERO_INDEX_MODELS.map((m) => ({
          id: m.id,
          object: "model",
          created,
          owned_by: "aras-yorguner-zero-index",
          description: m.description
        }))
      });
    }

    if (request.method !== "POST") {
      return jsonResponse(
        { error: { message: "Method Not Allowed", type: "invalid_request_error" } },
        405
      );
    }

    try {
      const body = await request.json();

      if (path === "/v1/chat/completions") {
        const {
          model = "zero-index-1",
          mode,
          messages = [],
          temperature,
          max_tokens: maxTokens
        } = body || {};

        const contents = normalizeOpenAiMessages(messages);
        if (contents.length === 0) {
          return jsonResponse(
            { error: { message: "En az bir kullanıcı mesajı gereklidir.", type: "invalid_request_error" } },
            400
          );
        }

        const result = await runZeroIndexInference({
          env,
          mode,
          modelId: model,
          contents,
          temperature,
          maxTokens
        });

        return jsonResponse({
          id: `zi-chatcmpl-${Date.now()}`,
          object: "chat.completion",
          created: Math.floor(Date.now() / 1000),
          model,
          choices: [
            {
              index: 0,
              message: { role: "assistant", content: result.reply },
              finish_reason: "stop"
            }
          ],
          usage: result.usage
        });
      }

      if (path === "/v1/chat" || path === "/api/chat") {
        const {
          mode = "GENERAL",
          model = "zero-index-1",
          history = [],
          message = "",
          imageBase64,
          imageMimeType,
          temperature,
          max_tokens: maxTokens
        } = body || {};

        if (!message && !imageBase64) {
          return jsonResponse(
            { error: { message: "Mesaj veya görsel zorunludur.", type: "invalid_request_error" } },
            400
          );
        }

        const contents = normalizeNativeContents({ history, message, imageBase64, imageMimeType });
        const result = await runZeroIndexInference({
          env,
          mode,
          modelId: model,
          contents,
          temperature,
          maxTokens
        });

        return jsonResponse({
          id: `zi_${Date.now()}`,
          engine: "Zero Index Engine",
          developer: "Aras Yorguner",
          model,
          reply: result.reply,
          usage: result.usage
        });
      }

      return jsonResponse(
        { error: { message: "Endpoint bulunamadı.", type: "not_found_error" } },
        404
      );
    } catch (err) {
      const mapped = mapPublicError(err);
      return jsonResponse(mapped.body, mapped.status);
    }
  }
};
