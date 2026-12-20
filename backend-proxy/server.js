// Standalone Node.js Express Server for Zero Index API
import "dotenv/config";
import express from "express";
import cors from "cors";
import helmet from "helmet";
import rateLimit from "express-rate-limit";
import chatHandler from "./api/chat.js";
import completionsHandler from "./api/completions.js";
import modelsHandler from "./api/models.js";
import keysHandler from "./api/keys.js";

const app = express();
const PORT = process.env.PORT || 8787;

app.use(helmet());
app.use(cors());
app.use(express.json({ limit: "15mb" }));

const limiter = rateLimit({
  windowMs: 60 * 1000,
  max: Number(process.env.RATE_LIMIT_PER_MIN || 30),
  standardHeaders: true,
  legacyHeaders: false,
  message: {
    error: {
      message: "Çok fazla istek gönderildi, lütfen kısa süre bekleyin.",
      type: "rate_limit_error"
    }
  }
});

app.get("/health", (_req, res) => {
  res.json({
    status: "ok",
    engine: "Zero Index Engine",
    developer: "Aras Yorguner",
    endpoints: ["/v1/keys/issue", "/v1/models", "/v1/chat", "/v1/chat/completions", "/api/chat"]
  });
});

app.post("/v1/keys/issue", limiter, keysHandler);
app.get("/v1/models", limiter, modelsHandler);
app.post("/v1/chat", limiter, chatHandler);
app.post("/api/chat", limiter, chatHandler);
app.post("/v1/chat/completions", limiter, completionsHandler);

app.listen(PORT, () => {
  console.log(`Zero Index API Server running on http://localhost:${PORT}`);
});
