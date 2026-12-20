// Zero Index API — Key Issuance Endpoint: POST /v1/keys/issue
// Called by the Zero Index Android Developer Portal to mint real, immediately-active zi_live_ keys.
import { issueSignedZeroIndexKey, mapPublicError } from "../lib/engine.js";

export default async function handler(req, res) {
  if (req.method === "OPTIONS") {
    return res.status(204).end();
  }
  if (req.method !== "POST") {
    return res.status(405).json({ error: { message: "Method Not Allowed", type: "invalid_request_error" } });
  }

  try {
    const { label = "Zero Index App Key", model = "zero-index-1" } = req.body || {};
    const issued = await issueSignedZeroIndexKey(process.env, { label, model });
    return res.status(201).json(issued);
  } catch (err) {
    const mapped = mapPublicError(err);
    return res.status(mapped.status).json(mapped.body);
  }
}
