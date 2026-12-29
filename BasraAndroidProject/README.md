# لعبة باصرة – مشروع Android

مشروع Android أصلي يفتح نسخة لعبة باصرة الموجودة في `app/src/main/assets/index.html` داخل WebView.

## فتح المشروع
- افتح هذا المجلد من AndroidIDE أو Android Studio.
- انتظر مزامنة Gradle.
- شغّل مهمة `assembleDebug` أو اضغط Run.
- ملف APK الناتج يكون عادةً في `app/build/outputs/apk/debug/app-debug.apk`.

## الإعدادات
- اسم التطبيق: باصرة
- Package: `com.basra.game`
- Minimum SDK: 23 (Android 6.0)
- Compile SDK: 35

## ملاحظة مهمة
هذا مشروع Android قابل للفتح والبناء، لكنه لم يُبنَ أو يُختبر على جهاز Android ضمن هذه الجلسة. محتوى اللعبة الحالي هو ملف المعاينة HTML المحفوظ داخل assets. ميزات الاتصال بين هاتفين عبر Wi‑Fi تحتاج اختبارًا فعليًا على جهازين، ولا يُعد وجود واجهة اللعبة وحده تأكيدًا لعمل اللعب الشبكي.
