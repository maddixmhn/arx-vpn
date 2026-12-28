<div dir="rtl">

<p align="center"><img src="desktop/icons/msx.png" width="112" alt=""></p>

# MSX

**یک برنامه به جای پنج تا.** همهٔ راه‌هایی که ممکن است لازم شود از پیش داخل آن است؛ اگر یکی بسته شد، راه را عوض می‌کنید، نه برنامه را.

[English](README.md)

## دریافت

| 📱 اندروید | 🐧 لینوکس | 🪟 ویندوز | 🍎 مک |
|---|---|---|---|
| **[دریافت](https://github.com/maddixmhn/msx/releases/download/v1.1.0/MSX-1.1.0-arm64-v8a.apk)** | [دریافت](https://github.com/maddixmhn/msx/releases/download/v1.1.0/MSX-1.1.0-x86_64.AppImage) | [دریافت](https://github.com/maddixmhn/msx/releases/download/v1.1.0/MSX-1.1.0-x86_64.msi) | [تراشهٔ اپل](https://github.com/maddixmhn/msx/releases/download/v1.1.0/MSX-1.1.0-macos-arm64.dmg) · [اینتل](https://github.com/maddixmhn/msx/releases/download/v1.1.0/MSX-1.1.0-macos-x86_64.dmg) |

قالب‌های دیگر و گوشی‌های قدیمی: [همهٔ فایل‌ها](https://github.com/maddixmhn/msx/releases/latest).

![MSX](images/app.png)

- **پروکسی:** VLESS (Reality، Vision، XHTTP)، VMess، Trojan، Shadowsocks، Hysteria2، TUIC، Naive، AnyTLS، ShadowTLS
- **تونل:** WireGuard، AmneziaWG، OpenVPN، OpenConnect، IKEv2، SSH
- **رایگان و بدون سرور:** WARP، Psiphon، Tor با پل
- **راه آخر:** تونل DNS

انتخاب خودکار، سرورها را می‌سنجد و اگر یکی از کار افتاد سراغ سریع‌ترین بعدی می‌رود. می‌توانید یک تونل را از داخل تونل دیگر رد کنید، برای هر برنامه مسیر جدا بگذارید و اتصال را در شبکهٔ خانگی به اشتراک بگذارید.

## ساخت سرور شخصی

از **افزودن سرور ← ساخت سرور شخصی** نشانی، کاربر و رمز یک سرور کوچک لینوکس (Ubuntu، Debian، Fedora) را وارد کنید. MSX با SSH وارد می‌شود، یک سرور خصوصی VLESS + REALITY نصب می‌کند و آن را به فهرست شما اضافه می‌کند. کلیدها روی همان سرور ساخته می‌شوند، رمز فقط یک بار استفاده و هرگز ذخیره نمی‌شود، و اجرای دوباره همان لینک را می‌دهد. اسکریپت: [server.sh](shared/src/commonMain/composeResources/files/setup/server.sh)؛ برای حذف کامل با `MSX_REMOVE=1` اجرایش کنید.

## قولی که نمی‌دهیم

هیچ برنامه‌ای نامرئی نیست. MSX آماری نمی‌فرستد، فقط با سرورها و بررسی‌هایی که خودتان استفاده می‌کنید تماس می‌گیرد و نامش را به آن‌ها اعلام نمی‌کند. شبکه همچنان می‌بیند که به یک نشانی وصل هستید.

[AGPL-3.0](LICENSE) · [اعلان‌ها](NOTICE)

</div>
