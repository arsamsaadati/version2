# سرور اختصاصی MLM VPN Studio (متصل به اپلیکیشن)

فایل‌های این پوشه بک‌اند کنترل و اشتراک **MLM VPN** را برای اپلیکیشن موبایل فراهم می‌کنند:

- `worker.js`: سرور کنترل و اشتراک Cloudflare Worker با مسیرهای `/v1/health`، `/v1/nodes`، `/s/<token>` (خروجی Base64 کانفیگ‌ها + هدر حجم `Subscription-Userinfo`) و صفحه وضعیت فارسی `/p/<token>`.
- `wrangler.toml`: تنظیمات استقرار روی Cloudflare Workers.
- `xray-reality-config.json`: کانفیگ هسته Xray سمت سرور لینوکس (VLESS + XTLS-Vision + REALITY).

## راه‌اندازی سریع سرور Worker

```bash
cd server/vpn-studio
npm install -g wrangler
wrangler login
wrangler secret put STUDIO_BEARER_TOKEN
wrangler deploy
```

## اتصال در اپلیکیشن
در تب **VPN** ← زیرتب **سرور اختصاصی**:
1. آدرس Worker دیپلوشده (مثلاً `https://mlmvpn-studio-server.yourname.workers.dev/mlmvpn`) را در فیلد آدرس استودیو وارد کنید.
2. توکن `STUDIO_BEARER_TOKEN` را وارد کرده و دکمه **اتصال و همگام‌سازی استودیو** را بزنید تا تمام نودها مستقیم به گوشی و کلود شما سینک شوند.
