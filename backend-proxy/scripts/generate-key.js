// Zero Index API Key Generator
// Run: npm run generate-key
import crypto from "node:crypto";

const prefix = process.argv.includes("--test") ? "zi_test_" : "zi_live_";
const randomHex = crypto.randomBytes(24).toString("hex");
const apiKey = `${prefix}${randomHex}`;

console.log("\nYeni Zero Index API Anahtarin Hazir:");
console.log("------------------------------------------------------------");
console.log(apiKey);
console.log("------------------------------------------------------------");
console.log("Bunu sunucundaki ZERO_INDEX_API_KEYS degiskenine ekle (virgulle birden fazla ekleyebilirsin).\n");
