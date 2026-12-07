# MAWJ Android TV Launcher

**MAWJ is a lightweight launcher for Android TV.** It provides an Arabic/English first-run setup, optional manually entered prayer times, remote-friendly app navigation, and an idle screensaver.

> **First public release:** this is the project's first published version. It is an early project and may contain bugs or unfinished behavior. Please report issues and contribute improvements; do not rely on its prayer-time display without checking the entered times against a trusted local timetable.

MAWJ uses a custom Canvas interface and has no external Android libraries. It is designed for TV remotes and low-memory Android TV devices.

## Features

- First launch: choose Arabic or English, then choose whether prayer times should be shown. MAWJ stores this display preference, not a religious identity.
- Optional prayer setup: enter a city and the five local prayer times from a trusted timetable. Times are entered manually; the app does not claim to calculate them automatically.
- Remote controls: arrows navigate, **OK** opens an app, long-press **OK** to move an app, and **MENU** opens MAWJ settings.
- A direct TV settings shortcut beside installed apps.
- Clock digit style and 12/24-hour format settings.
- Configurable idle delay and lightweight animated screensaver.
- Installed TV apps are discovered dynamically; no app names are hard-coded.

## Requirements

- Android 6.0 or later (API 23+).
- Android Studio with JDK 17 or 21 and Android SDK Platform 35 to build.
- Android TV or a device with a D-pad/remote for the intended experience.

## Build

Open this folder in Android Studio and build the `assembleDebug` variant. The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

The APK in `release/` is a development build signed with the Android debug key. It is for testing and is not a production signing setup.

## Install and open

1. Install the APK on the TV, or copy it to a USB drive and open it with a file manager.
2. On first launch, select **العربية** or **English**.
3. Choose whether to show prayer times. If enabled, enter your city and the five times from a reliable local timetable. You can also set them later from **MENU → Settings → Prayer times**.
4. Press **Home** and select MAWJ as the default launcher if Android TV asks.
5. Use the remote arrows to select an app and press **OK** to open it.

The screensaver can be previewed and its idle delay changed from **MENU → Settings**. To use it as the TV's system screensaver, select MAWJ in Android TV's screensaver settings if the device exposes that option.

## Walkthrough

[Watch the Arabic/English setup and remote-control walkthrough](media/MAWJ-Walkthrough.mp4). It is a designed visual guide, not a recording from a physical TV.

## Open source and contributions

MAWJ is released under the MIT License. The source is open for developers to study, modify, and improve. Pull requests and bug reports are welcome. See [`CONTRIBUTING.md`](CONTRIBUTING.md) for a short guide.

## Prayer-time accuracy

MAWJ has no location permission, network service, or automatic prayer-time calculation. Enter the times for your city from a trusted local mosque or timetable. Verify them locally before relying on them.

---

# مشغّل MAWJ لأجهزة Android TV

**MAWJ مشغّل خفيف لأجهزة Android TV.** يوفر إعدادًا أوليًا بالعربية أو الإنجليزية، وأوقات صلاة اختيارية تُدخل يدويًا، وتنقلًا بالريموت، وشاشة توقف عند الخمول.

> **أول إصدار عام:** هذه أول نسخة منشورة من المشروع، وما زال في بدايته وقد توجد أخطاء أو خصائص غير مكتملة. نرحب بالإبلاغ عن المشكلات والمساهمة في تحسينه. لا تعتمد على أوقات الصلاة قبل التحقق من إدخالها ومقارنتها بجدول محلي موثوق.

الواجهة مرسومة مباشرة على Canvas لتقليل الاعتماد على المكتبات، والتنقل مصمم للريموت.

## الخصائص

- عند أول فتح: اختر العربية أو الإنجليزية، ثم اختر إظهار أوقات الصلاة أو إخفاءها. يحفظ التطبيق اختيار العرض فقط، ولا يحفظ هوية دينية.
- للمواقيت: أدخل اسم المدينة وأوقات الصلوات الخمس من جدول محلي موثوق. الإدخال يدوي، ولا يدّعي التطبيق حساب المواقيت تلقائيًا.
- الأسهم للتنقل، و**OK** لفتح التطبيق، والضغط المطوّل على **OK** لنقل التطبيق، وزر **MENU** لإعدادات MAWJ.
- اختصار مستقل لإعدادات التلفاز بجانب التطبيقات.
- تخصيص أرقام الساعة ونظام 12/24 ساعة.
- تحديد مدة الخمول ومعاينة شاشة التوقف ذات الحركة الخفيفة.
- اكتشاف التطبيقات المثبتة تلقائيًا.

## المتطلبات والبناء

- Android 6.0 أو أحدث (API 23+).
- للبناء: Android Studio وJDK 17 أو 21 وAndroid SDK Platform 35.
- افتح هذا المجلد في Android Studio وابنِ `assembleDebug`. ينتج APK داخل `app/build/outputs/apk/debug/`.

ملف APK داخل `release/` نسخة تطوير موقّعة بمفتاح Android debug، ومخصصة للتجربة وليست إعداد توقيع إنتاجي.

## التثبيت والفتح

1. ثبّت APK على التلفاز، أو انسخه إلى USB وافتحه من مدير الملفات.
2. عند أول فتح، اختر **العربية** أو **English**.
3. اختر إظهار أوقات الصلاة. عند تفعيلها، أدخل مدينتك ومواقيت الصلاة الخمسة من جدول محلي موثوق. ويمكنك ضبطها لاحقًا عبر **MENU ← الإعدادات ← أوقات الصلاة**.
4. اضغط زر **Home** واختر MAWJ كمشغّل افتراضي إذا طلب Android TV ذلك.
5. تنقّل بالأسهم إلى التطبيق المطلوب واضغط **OK** لفتحه.

يمكن معاينة شاشة التوقف وتغيير مدة الخمول من **MENU ← الإعدادات**. ولجعلها شاشة توقف النظام، اختر MAWJ من إعدادات شاشة التوقف في التلفاز إذا كان الجهاز يعرض هذا الخيار.

## فيديو الشرح

[شاهد شرح البداية والريموت بالعربية والإنجليزية](media/MAWJ-Walkthrough.mp4). هذا عرض مرئي مصمم، وليس تسجيلًا من تلفاز فعلي.

## المصدر المفتوح والمساهمة

المشروع متاح برخصة MIT؛ يمكن للمطورين قراءة المصدر وتعديله وتحسينه وفق شروط الرخصة. نرحب بالمساهمات وبلاغات الأخطاء. راجع [`CONTRIBUTING.md`](CONTRIBUTING.md) للتفاصيل المختصرة.

## دقة أوقات الصلاة

لا يطلب MAWJ صلاحية الموقع ولا يستخدم اتصالًا شبكيًا أو حسابًا تلقائيًا للمواقيت. أدخل أوقات مدينتك من مسجد أو جدول محلي موثوق وتأكد منها قبل الاعتماد عليها.
