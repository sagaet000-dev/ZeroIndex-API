# Zero Index API — Kurulum ve Kullanım Rehberi

**Developed by Aras Yorguner | Zero Index**

Bu klasör, **Zero Index** için kendi marka API servisindir. Gerçek üst katman API anahtarını (`UPSTREAM_API_KEY`) sadece sunucuda gizler, kendi ürettiğin **`zi_live_...`** Zero Index API anahtarlarıyla yetkilendirme yapar ve Zero Index kimliğini (`systemPrompt.js`) her istekte sunucu tarafında zorunlu olarak enjekte eder.

## Desteklenen Endpoint'ler
- `GET /v1/models` — Zero Index modellerini listeler (`zero-index-1`, `zero-index-code`, `zero-index-study`, `zero-index-creative`)
- `POST /v1/chat/completions` — **OpenAI-uyumlu** sohbet endpoint'i (herhangi bir web sitesi, Python, JS veya SDK ile doğrudan çalışır)
- `POST /v1/chat` (ve `POST /api/chat`) — Zero Index yerel/mobil endpoint'i (görsel + geçmiş destekli)
- `POST /v1/keys/issue` — Zero Index Android uygulamasındaki **Zero Index API** ekranından anında imzalı `zi_live_...` anahtarı üretir
- `GET /health` — Sunucu sağlık kontrolü

## 1. Uygulama İçinden veya Terminalden API Anahtarı Üret

### A) Zero Index Android Uygulaması İçinden (Önerilen)
1. Aşağıdaki gibi `backend-proxy/` sunucunu yayınlarken `ZERO_INDEX_SIGNING_SECRET` değişkenine rastgele uzun bir gizli metin ekle.
2. Zero Index Android uygulamasını aç → Sol Menü (veya Ayarlar) → **Zero Index API** ekranına gir.
3. Sunucu adresini (`https://<proje-adin>.vercel.app`) kaydet ve **"API Key Oluştur"** butonuna bas. Üretilen `zi_live_...` anahtarı sunucun tarafından anında doğrulanır ve Web / Python / Kotlin / cURL kodları hazır olarak kopyalanabilir.

### B) Terminalden Statik Anahtar Üretmek
```bash
cd backend-proxy
npm run generate-key
```
Çıkan `zi_live_...` anahtarını sunucundaki `ZERO_INDEX_API_KEYS` ortam değişkenine ekle (birden fazla kullanıcı/uygulama için virgülle ayırarak birden çok anahtar ekleyebilirsin).

## 2. Ücretsiz Yayınlama Seçenekleri

### A) Vercel (En Hızlı — 2 Dakika)
1. `backend-proxy/` klasörünü GitHub'a yükle veya `npx vercel --prod` ile yayınla.
2. Vercel → **Settings → Environment Variables** kısmına ekle:
   - `UPSTREAM_API_KEY` = gerçek API anahtarın
   - `ZERO_INDEX_SIGNING_SECRET` = uygulama içinden üretilen `zi_live_...` anahtarlarını doğrulayan rastgele gizli metin
   - `ZERO_INDEX_API_KEYS` = (isteğe bağlı) elle eklemek istediğin statik `zi_live_...` anahtar(lar)ı
   - `UPSTREAM_MODEL` = `gemini-4-neon`
3. API adresin hazır: `https://<proje-adin>.vercel.app/v1/chat/completions`

### B) Yerel / VPS / Render (Node.js Express)
```bash
cd backend-proxy
cp .env.example .env
npm install
npm start
```

### C) Cloudflare Workers
`cloudflare-worker.js` dosyasını Wrangler ile yayınla ve şu gizli değişkenleri ekle:
```bash
wrangler secret put UPSTREAM_API_KEY
wrangler secret put ZERO_INDEX_API_KEYS
```

## 3. Kullanım Örnekleri

### cURL (OpenAI-uyumlu `/v1/chat/completions`)
```bash
curl https://SENIN-DOMAİNİN/v1/chat/completions \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer zi_live_SENIN_ANAHTARIN" \
  -d '{
    "model": "zero-index-code",
    "messages": [
      { "role": "user", "content": "Python ile asal sayı bulan fonksiyon yaz." }
    ]
  }'
```

### JavaScript / Web Uygulaması
```javascript
const res = await fetch("https://SENIN-DOMAİNİN/v1/chat/completions", {
  method: "POST",
  headers: {
    "Content-Type": "application/json",
    "Authorization": "Bearer zi_live_SENIN_ANAHTARIN"
  },
  body: JSON.stringify({
    model: "zero-index-1",
    messages: [{ role: "user", content: "Seni kim geliştirdi?" }]
  })
});
const data = await res.json();
console.log(data.choices[0].message.content);
```
