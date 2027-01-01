# TGS Studio Ultra v4 (Android — Kotlin + Jetpack Compose + Rust JNI)

تطبيق أندرويد أوفلاين 100% بتصميم Neo-Bento (Acid Lime + Royal Purple) لإنشاء وتعديل وتحويل وفحص ملصقات تليجرام المتحركة بصيغة `.tgs` وحفظها مباشرة في `Download/Tgs Telegram`.

## المميزات الكاملة في النسخة v4
1. **استوديو تصميم بأسلوب CapCut و PicsArt:**
   - تحريك وتكبير وتدوير أي عنصر باللمس مباشرة على الكانفاس + **شبكة محاذاة وحدود أمان تليجرام (Safe Margin)**.
   - شريط أدوات سريع: **توسيط، قلب أفقي/رأسي، قفل الطبقة، شفافية، و Undo/Redo**.
   - **خط زمني (Timeline)** متعدد الطبقات + تحكم في فريم البداية والنهاية لكل طبقة.
   - **100 حركة جاهزة** مقسمة لـ 5 فئات (دخول، خروج، مستمر، كومبو CapCut، مسار/رسم).
   - **16 فلتر ألوان PicsArt** فورية متوافقة 100% مع TGS بدون زيادة الحجم.
   - نصوص عربية وإنجليزية بأي خط `.ttf`/`.otf` من الهاتف + **16 أيقونة فيكتور جاهزة** + استيراد **SVG** + **رسم حر باللمس**.
2. **محرر وفاحص ملفات TGS الجاهزة (TGS Toolkit):**
   - فتح أي ملف `.tgs` أو Lottie `.json` جاهز، فحص توافقه مع تليجرام، استبدال ألوانه، تطبيق الفلاتر الـ 16، إخفاء/حذف طبقاته، وتغيير سرعته.
3. **جسر Rust JNI (`tgradish-tgs` + Zopfli) + محوّل الصور و Pixel Art:**
   - مجلد `rust_tgradish_bridge/` جاهز لبناء `libtgradish_jni.so` بضغط Zopfli فائق.
   - لو بنيت الـ APK مباشرة بدون تشغيل `cargo-ndk`، التطبيق بيشتغل فوراً بمحرك Kotlin البديل بدون أي أخطاء.

## طريقة بناء الـ APK
1. افتح مجلد `TgsStudio` في **Android Studio** (JDK 17).
2. *(اختياري لتفعيل ضغط Zopfli النيتيف بـ Rust)* شغّل قبل البناء:
   ```bash
   cd rust_tgradish_bridge && ./build_android_jni.sh
   ```
3. اضغط **Build → Build Bundle(s) / APK(s) → Build APK(s)** أو `./gradlew assembleDebug`.
