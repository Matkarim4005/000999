# Casino Screen OCR — Android 16 boshlang‘ich loyiha

Ushbu ZIP — Android Studio/AndroidIDE orqali yig‘ish uchun Kotlin manba kodi. Bu tayyor APK emas.

## Imkoniyatlar
- Android MediaProjection orqali foydalanuvchi ruxsati bilan ekran tasvirini olish
- Google ML Kit yordamida lotin yozuvidagi ekrandagi matnni tanish
- Taxminan 1 soniyalik minimal skanerlash oralig‘i
- Natijalarni ilovaning ichki xotirasidagi `ocr_history.csv` fayliga vaqt bilan yozish

## Muhim cheklovlar
- Android ekranni kuzatish uchun foydalanuvchi ruxsatini talab qiladi.
- Ayrim ilovalar xavfsizlik sabab ekran tasvirini bloklashi mumkin.
- Ushbu boshlang‘ich kod faqat lotin OCR modelidan foydalanadi; boshqa yozuvlar uchun alohida model kerak.
- Tarixni eksport qilish va OCR hududini tanlash keyingi versiyada qo‘shiladi.
- `MediaProjection` tokenini qayta ishlatib bo‘lmaydi; har bir yangi sessiya uchun tizim ruxsati qayta so‘raladi.
- APK yig‘ishdan oldin qurilmada sinov, Android 16 foreground service tekshiruvi va xatolarni tuzatish zarur.

## Yig‘ish
Loyihani Android Studio yoki AndroidIDE ichida oching, Gradle sync qiling va debug APK yarating.

## GitHub orqali APK yig‘ish
1. ZIP arxivni oching va ichidagi barcha fayllarni GitHub repository'ning `main` branch'iga yuklang.
2. GitHub repository sahifasida **Actions** bo‘limini oching.
3. `Build Android APK` workflow avtomatik ishga tushadi (yoki **Run workflow** ni bosing).
4. Yig‘ilish tugagach, workflow run sahifasining pastidagi **Artifacts** bo‘limidan `CasinoScreenOCR-debug` faylini yuklab oling.
5. ZIP artifact ichidagi `app-debug.apk` faylini telefonga o‘rnating.

Eslatma: birinchi build xato bersa, Actions sahifasidagi xato logini yuboring; tuzatib beraman.
