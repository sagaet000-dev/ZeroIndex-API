// Zero Index API — Native Endpoint: POST /v1/chat (alias: POST /api/chat)
import {
  mapPublicError,
  normalizeNativeContents,
  runZeroIndexInference,
  verifyZeroIndexApiKey
} from "../lib/engine.js";

export default async function handler(req, res) {
  if (req.method === "OPTIONS") {
    return res.status(204).end();
  }
  if (req.method !== "POST") {
    return res.status(405).json({ error: { message: "Method Not Allowed", type: "invalid_request_error" } });
  }

  const auth = await verifyZeroIndexApiKey(req.headers, process.env);
  if (!auth.ok) {
    return res.status(auth.status).json({ error: { message: auth.error, type: "authentication_error" } });
  }

  try {
    const {
      mode = "GENERAL",
      model = "zero-index-1",
      history = [],
      message = "",
      imageBase64,
      imageMimeType,
      temperature,
      max_tokens: maxTokens
    } = req.body || {};

    if (!message && !imageBase64) {
      return res.status(400).json({
        error: { message: "Mesaj veya görsel zorunludur.", type: "invalid_request_error" }
      });
    }

    const contents = normalizeNativeContents({ history, message, imageBase64, imageMimeType });
    const result = await runZeroIndexInference({
      env: process.env,
      mode,
      modelId: model,
      contents,
      temperature,
      maxTokens
    });

    return res.status(200).json({
      id: `zi_${Date.now()}`,
      engine: "Zero Index Engine",
      developer: "Aras Yorguner",
      model,
      reply: result.reply,
      usage: result.usage
    });
  } catch (err) {
    const mapped = mapPublicError(err);
    return res.status(mapped.status).json(mapped.body);
  }
}
