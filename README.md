# أسفلت الأسطورة — Apex Drift

لعبة سباق سيارات خارقة للأندرويد (Kotlin & Jetpack Compose) باللغة العربية الكاملة (**RTL**)، مستوحاة من أسلوب **Asphalt 8/9** و **Need for Speed** و **Burnout** و **Forza Horizon** مع دعم سحابي وذكاء اصطناعي متقدم.

## الروابط السريعة
- **صفحة الموقع (GitHub Pages):** `https://hazem304.github.io/legends-Apex/`
- **المعاينة المباشرة على المنصة:** https://ais-pre-ezdg4rfcluaspkumdc42cw-771914108793.europe-west2.run.app
- **تحميل ملف APK (أحدث إصدار):** https://github.com/hazem304/legends-Apex/releases/latest

## أبرز المميزات
- **15 سيارة خارقة** موزعة على الفئات `D, C, B, A, S` (منها Bugatti Bolide و Koenigsegg Jesko Absolut و Pagani Huayra R و Ferrari SF90 و Nissan GT-R R35 Nismo و BMW M3 GTR Street).
- **4 حلبات بأجواء ديناميكية وتأثير حقيقي للتماسك:** طوكيو الليلي الممطر، دبي الغروب الذهبي، جبال الألب آيسلندا، والميناء والمطار السري.
- **7 أنماط سباق:** الكلاسيكي، العدوى، الإقصاء، تحطيم البوابات، مطاردة الشرطة (Heat 1–5)، تحدي الشبح، والجائزة الكبرى.
- **جراج ثلاثي الأبعاد تفاعلي:** تدوير حر، انعكاس أرضية، تغيير الطلاء والخامة (`Clearcoat / Carbon / Matte`)، النيون السفلي، الجنوط، الأجنحة، واختبار صوت العادم واللهب.
- **عداد RPM رقمي وتناظري + 3 أوضاع تحكم:** إمالة ولمس، أزرار Asphalt 8، والقيادة الذكية.
- **خدمات Firebase:** تسجيل دخول Google عبر Credential Manager، حفظ سحابي في Firestore، ومهندس سباق ومولد تصاميم بالذكاء الاصطناعي.

## تفعيل GitHub Pages (لإزالة خطأ 404)
بعد رفع هذا المشروع إلى مستودع `hazem304/legends-Apex`:
1. افتح تبويب **Settings** داخل المستودع على GitHub.
2. اختر **Pages** من القائمة الجانبية.
3. تحت **Build and deployment → Source** اختر **Deploy from a branch**.
4. اختر الفرع `main` والمجلد `/ (root)` ثم اضغط **Save**.
5. خلال دقيقة إلى دقيقتين ستعمل الصفحة على:
   `https://hazem304.github.io/legends-Apex/`

## إضافة ملف APK إلى زر التحميل
1. صدّر ملف الـ **APK** من قائمة الإعدادات في المنصة (أو عبر `./gradlew :app:assembleDebug`).
2. في مستودع GitHub افتح **Releases → Draft a new release**.
3. أضف رقم إصدار مثل `v1.0.0`، ثم أرفق ملف الـ `.apk` وانشر الإصدار (**Publish release**).
4. سيعمل زر **تحميل ملف APK** في صفحة الموقع تلقائياً لتحميل آخر إصدار.
