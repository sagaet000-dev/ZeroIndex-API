// Zero Index API — OpenAI-Compatible Endpoint: POST /v1/chat/completions
// Allows plugging Zero Index API directly into any app, website, Python, JS, or SDK client.
import {
  mapPublicError,
  normalizeOpenAiMessages,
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
      model = "zero-index-1",
      mode,
      messages = [],
      temperature,
      max_tokens: maxTokens
    } = req.body || {};

    const contents = normalizeOpenAiMessages(messages);
    if (contents.length === 0) {
      return res.status(400).json({
        error: { message: "En az bir kullanıcı mesajı gereklidir.", type: "invalid_request_error" }
      });
    }

    const result = await runZeroIndexInference({
      env: process.env,
      mode,
      modelId: model,
      contents,
      temperature,
      maxTokens
    });

    const created = Math.floor(Date.now() / 1000);
    return res.status(200).json({
      id: `zi-chatcmpl-${Date.now()}`,
      object: "chat.completion",
      created,
      model,
      choices: [
        {
          index: 0,
          message: {
            role: "assistant",
            content: result.reply
          },
          finish_reason: "stop"
        }
      ],
      usage: result.usage
    });
  } catch (err) {
    const mapped = mapPublicError(err);
    return res.status(mapped.status).json(mapped.body);
  }
}
