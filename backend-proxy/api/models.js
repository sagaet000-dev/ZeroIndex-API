// Zero Index API — Model Discovery Endpoint: GET /v1/models
import { ZERO_INDEX_MODELS } from "../systemPrompt.js";
import { verifyZeroIndexApiKey } from "../lib/engine.js";

export default async function handler(req, res) {
  if (req.method === "OPTIONS") {
    return res.status(204).end();
  }
  if (req.method !== "GET") {
    return res.status(405).json({ error: { message: "Method Not Allowed", type: "invalid_request_error" } });
  }

  const auth = await verifyZeroIndexApiKey(req.headers, process.env);
  if (!auth.ok) {
    return res.status(auth.status).json({ error: { message: auth.error, type: "authentication_error" } });
  }

  const created = Math.floor(Date.now() / 1000);
  return res.status(200).json({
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
