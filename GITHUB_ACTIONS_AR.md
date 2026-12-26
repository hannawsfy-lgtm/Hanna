# بناء ملف APK تلقائياً عبر GitHub Actions (بدون Android Studio)

تم إضافة ملف [`.github/workflows/build-apk.yml`](.github/workflows/build-apk.yml) الذي يقوم تلقائياً بـ:
1. إعداد **JDK 17** و**Android SDK** و**Gradle 8.9**.
2. تشغيل اختبارات الوحدة (`gradle testDebugUnitTest`).
3. بناء ملف التثبيت (`gradle assembleDebug`).
4. رفع **`app-debug.apk`** كملف جاهز للتحميل باسم **`Hanna-debug-apk`**.

## خطوات التحميل
1. ارفع المشروع إلى مستودع GitHub (أو وصّل إضافة GitHub هنا لأقوم بإنشاء المستودع ورفعه تلقائياً).
2. افتح تبويب **Actions** داخل المستودع.
3. اختر آخر تشغيل لـ **Build Hanna APK** (أو اضغط **Run workflow** يدوياً).
4. بعد اكتمال البناء، انزل إلى قسم **Artifacts** واضغط **`Hanna-debug-apk`** لتحميل الملف المضغوط وبداخله `app-debug.apk`.
5. انقل `app-debug.apk` إلى هاتفك الأندرويد وقم بتثبيته!
