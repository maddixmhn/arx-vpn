<div dir="rtl">

<p align="center"><img src="desktop/icons/arx-vpn.png" width="112" alt=""></p>

# ARX VPN

**یک برنامه به جای پنج تا.** همهٔ راه‌هایی که ممکن است لازم شود از پیش داخل آن است؛ اگر یکی بسته شد، راه را عوض می‌کنید، نه برنامه را.

[English](README.md)

## دریافت

| 📱 اندروید | 🐧 لینوکس | 🪟 ویندوز | 🍎 مک |
|---|---|---|---|
| **[دریافت](https://github.com/maddixmhn/arx-vpn/releases/download/v0.0.0.1/ARX-VPN-0.0.0.1-universal.apk)** | [دریافت](https://github.com/maddixmhn/arx-vpn/releases/download/v0.0.0.1/ARX-VPN-0.0.0.1-x86_64.AppImage) | [دریافت](https://github.com/maddixmhn/arx-vpn/releases/download/v0.0.0.1/ARX-VPN-0.0.0.1-x86_64.msi) | [تراشهٔ اپل](https://github.com/maddixmhn/arx-vpn/releases/download/v0.0.0.1/ARX-VPN-0.0.0.1-macos-arm64.dmg) · [اینتل](https://github.com/maddixmhn/arx-vpn/releases/download/v0.0.0.1/ARX-VPN-0.0.0.1-macos-x86_64.dmg) |

قالب‌های دیگر و گوشی‌های قدیمی: [همهٔ فایل‌ها](https://github.com/maddixmhn/arx-vpn/releases/latest).

![ARX VPN](images/app.png)

- **پروکسی:** VLESS (Reality، Vision، XHTTP)، VMess، Trojan، Shadowsocks، Hysteria2، TUIC، Naive، AnyTLS، ShadowTLS
- **تونل:** WireGuard، AmneziaWG، OpenVPN، OpenConnect، IKEv2، SSH
- **رایگان و بدون سرور:** WARP، Psiphon، Tor با پل
- **راه آخر:** تونل DNS

انتخاب خودکار، سرورها را می‌سنجد و اگر یکی از کار افتاد سراغ سریع‌ترین بعدی می‌رود. می‌توانید یک تونل را از داخل تونل دیگر رد کنید، برای هر برنامه مسیر جدا بگذارید و اتصال را در شبکهٔ خانگی به اشتراک بگذارید.

## ساخت سرور شخصی

از **افزودن سرور ← ساخت سرور شخصی** نشانی، کاربر و رمز یک سرور کوچک لینوکس (Ubuntu، Debian، Fedora) را وارد کنید. ARX VPN با SSH وارد می‌شود، یک سرور خصوصی VLESS + REALITY نصب می‌کند و آن را به فهرست شما اضافه می‌کند. کلیدها روی همان سرور ساخته می‌شوند، رمز فقط یک بار استفاده و هرگز ذخیره نمی‌شود، و اجرای دوباره همان لینک را می‌دهد. اسکریپت: [server.sh](shared/src/commonMain/composeResources/files/setup/server.sh)؛ برای حذف کامل با `ARX_REMOVE=1` اجرایش کنید.

## سرور از همان اولین اجرا

پیش از داشتن سرور هم می‌توانید از برنامه استفاده کنید. **منابع** فهرست‌های عمومی سرور را نگه می‌دارد؛ آن‌هایی که آزمایش شده‌اند روشن‌اند، هر شش ساعت دوباره خوانده، آزمایش و مرتب می‌شوند و سرورهای خاموش کنار می‌روند. لینک اشتراک خودتان را هم همان‌جا بگذارید.

سرورهای عمومی مال غریبه‌هاست. آن‌ها می‌بینند به کدام سایت می‌روید، ولی کارتان را داخل سایت‌های https نمی‌بینند. برای کار خصوصی سرور خودتان را بسازید. پروکسی‌های سادهٔ SOCKS5 و HTTP برچسب «اعتماد کم» دارند، از اول خاموش‌اند و انتخاب خودکار بدون اجازهٔ شما سراغشان نمی‌رود.

## قولی که نمی‌دهیم

هیچ برنامه‌ای نامرئی نیست. ARX VPN آماری نمی‌فرستد، فقط با سرورها و بررسی‌هایی که خودتان استفاده می‌کنید تماس می‌گیرد و نامش را به آن‌ها اعلام نمی‌کند. شبکه همچنان می‌بیند که به یک نشانی وصل هستید.

[AGPL-3.0](LICENSE) · [اعلان‌ها](NOTICE)

</div>
