# پنل مدیریت تحت وب «کافی نت من» (متصل به دیتابیس اپلیکیشن)

این پنل مدیریت به صورت مستقیم به همان پروژه Firebase و دیتابیس Firestore اپلیکیشن اندروید متصل است و سفارش‌های ثبت‌شده در تب **کافی نت من** را به صورت لحظه‌ای نمایش می‌دهد و وضعیت و پاسخ کارشناس را به گوشی برمی‌گرداند.

## مسیر فایل‌ها
- `server/kafinet-admin/index.html`
- `server/kafinet-admin/styles.css`
- `server/kafinet-admin/app.js`
- `server/kafinet-admin/server.js`

## اجرای محلی یا روی سرور
```bash
cd server/kafinet-admin
node server.js
```
سپس در مرورگر باز کنید: `http://localhost:4173` (یا روی Firebase Hosting / Cloudflare Pages آپلود کنید تا روی دامنه HTTPS عمومی اجرا شود؛ توجه: دامنه میزبان را در بخش Authorized Domains کنسول Firebase Auth اضافه کنید).
