// Zero Index API — Health Endpoint for Vercel: GET /health
export default function handler(req, res) {
  if (req.method === "OPTIONS") {
    return res.status(204).end();
  }
  return res.status(200).json({
    status: "ok",
    engine: "Zero Index Engine",
    developer: "Aras Yorguner",
    endpoints: ["/v1/keys/issue", "/v1/models", "/v1/chat", "/v1/chat/completions", "/api/chat"]
  });
}
