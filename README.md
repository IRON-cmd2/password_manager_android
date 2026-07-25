# 🔐 رمزبان (Ramzban) — مدیر رمز عبور آفلاین اندروید

اپلیکیشن مدیریت رمز عبور **کاملاً آفلاین** با رابط کاربری **فارسی و راست‌چین (RTL)**، ساخته‌شده با جدیدترین فناوری‌های پایدار اندروید.

> ساخته شده توسط کوروش و نوا — Created by Korosh and Nova

## ✨ امکانات

| دسته | قابلیت‌ها |
|---|---|
| 🔒 امنیت | رمز اصلی، AES-256-GCM، PBKDF2 (۲۱۰هزار تکرار)، Android Keystore، FLAG_SECURE، پاک‌سازی خودکار کلیپ‌بورد، قفل خودکار |
| 📋 مدیریت | افزودن/ویرایش/حذف رمز، جستجو، مرتب‌سازی، دسته‌بندی، علاقه‌مندی‌ها، نام کاربری، ایمیل، یادداشت |
| 🎲 ابزار | تولیدکننده‌ی رمز امن (SecureRandom)، سنجش قدرت رمز |
| 💾 پشتیبان | خروجی/ورودی رمز شده با AES-256 در محل دلخواه (SAF) |
| 🎨 شخصی‌سازی | پوسته روشن/تیره/سیستم، ۶ رنگ اصلی، اندازه‌ی قلم، نمایش فهرستی/شبکه‌ای، صفحه‌ی شروع، و … |

## 🏗 معماری

```
app/
 └── src/main/java/com/koroshnova/passwordmanager/
     ├── core/            ← منطق خالص (رمزنگاری، تولید رمز، کلیپ‌بورد امن)
     │   ├── crypto/      ← CryptoEngine, KeystoreManager, VaultManager, SessionKeyHolder
     │   ├── generator/   ← PasswordGenerator, PasswordStrengthMeter
     │   └── clipboard/   ← SecureClipboard
     ├── data/            ← لایه‌ی داده
     │   ├── db/          ← Room (Entity, DAO, Database)
     │   ├── repository/  ← PasswordRepository (رمزنگاری شفاف)
     │   ├── backup/      ← BackupCodec (پشتیبان رمز شده)
     │   └── settings/    ← SettingsManager
     ├── domain/model/    ← مدل‌های دامنه
     └── ui/              ← MVVM + Navigation Component + ViewBinding
         ├── lock/  vault/  detail/  edit/  generator/  settings/  common/
```

### معماری امنیتی (Envelope Encryption)

1. **DEK** (کلید داده): کلید تصادفی AES-256 — همه‌ی فیلدهای حساس با آن رمز می‌شوند.
2. **KEK**: با PBKDF2-HMAC-SHA256 از رمز اصلی کاربر مشتق می‌شود.
3. DEK با KEK پیچیده و سپس با کلید سخت‌افزاری **Android Keystore** دوباره رمز می‌شود.
4. با قفل شدن برنامه، کلید نشست بلافاصله از حافظه پاک می‌شود.
5. هیچ رمزی به‌صورت متن ساده ذخیره یا لاگ نمی‌شود (حذف لاگ‌ها با R8 در نسخه‌ی انتشار).

## 🛠 فناوری‌ها

Kotlin • Material Design 3 • MVVM • Clean Architecture • Repository Pattern • Room • StateFlow • Coroutines • Navigation Component • ViewBinding • Android Keystore • R8

## 📱 سازگاری

اندروید ۱۰ تا ۱۵ (minSdk 29 / targetSdk 35) — بدون مجوز اینترنت، بدون تبلیغات، بدون سرویس ابری.

## 🔧 بیلد

```bash
./gradlew assembleRelease
```

خروجی: `app/build/outputs/apk/release/app-release.apk`

بیلد خودکار و انتشار APK از طریق GitHub Actions انجام می‌شود (`.github/workflows/android.yml`).

## 🧪 تست

```bash
./gradlew testDebugUnitTest lintRelease
```

تست‌های واحد: رمزنگاری (round-trip، کلید نادرست، دستکاری داده)، تولید رمز، سنجش قدرت، پشتیبان‌گیری (فایل خراب، رمز نادرست، پایگاه داده‌ی خالی و بزرگ).
