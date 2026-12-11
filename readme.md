# YT Clip Studio — Android (v2.0)

A native Android video & audio downloader and clipper powered by **yt-dlp** (`youtubedl-android`) and **FFmpeg**, built with **Kotlin** and **Jetpack Compose** — download from **1,000+ websites**, track live speed/percentage/ETA in-app and in Android notifications, trim segments accurately, smart-split large files (`> 45 MB`), and manage your Queue & History directly on your phone.

> **Français :** Application Android native de téléchargement et de découpe vidéo/audio propulsée par **yt-dlp** et **FFmpeg**, conçue en **Kotlin** et **Jetpack Compose** : téléchargez depuis **plus de 1 000 sites**, suivez la progression en direct (%, vitesse, temps restant + notification), découpez avec précision, divisez les gros fichiers (`> 45 Mo`) et gérez votre file d'attente et votre historique.

> **العربية:** تطبيق أندرويد أصلي لتحميل الفيديوهات والصوتيات وقصّها وتقسيمها، مبني بـ **Kotlin** و**Jetpack Compose** ومدعوم بمحركي **yt-dlp** و**FFmpeg** — يدعم التحميل من **أكثر من 1000 موقع**، متابعة التحميل لحظياً (النسبة المئوية والسرعة والوقت المتبقي + إشعار الهاتف)، القصّ الدقيق، التقسيم الذكي (`> 45 MB`)، قائمة المهام، وسجل التحميلات.

---

## 🌐 Supported Sites / Sites supportés / المواقع المدعومة

Powered by **yt-dlp**, the app supports **1,000+ websites**, including:
- **Video:** YouTube, YouTube Shorts, Vimeo, Dailymotion, Twitch, Kick, Bilibili, Rumble
- **Social Media:** TikTok, Instagram (Reels / Posts), Facebook, X (Twitter), Reddit, Threads, Pinterest
- **Audio:** SoundCloud, Bandcamp, Mixcloud, YouTube Music

*(Full list: [yt-dlp supported sites](https://www.google.com/search?q=https%3A%2F%2Fgithub.com%2Fyt-dlp%2Fyt-dlp%2Fblob%2Fmaster%2Fsupportedsites.md))*

---

## ✨ What's in v2.0 / Nouveautés v2.0 / مميزات الإصدار 2.0

### English
- **Live Progress & Notification Tracking:** Always-visible telemetry card showing **Percentage (`%`)**, **Download Speed**, **ETA**, and **File Size**, plus live **Android Status Bar Notifications**.
- **Precision Clipping:** Interactive `RangeSlider` combined with editable `HH:MM:SS` Start/End fields, `-5s / +5s` quick nudge buttons, clip duration badge, and `Full Video` mode (automatically locked during fetching or `Audio MP3` mode).
- **MP4 Video & MP3 Audio:** Download MP4 videos (`360p`, `480p`, `720p`, `1080p`, `Best`) or extract `MP3` audio with selectable bitrate (`128k`, `192k`, `320k`).
- **Custom Filename + Open & Share:** Edit the output filename before downloading, and open or share finished files directly from the app.
- **Batch Queue & Searchable History:** Queue multiple downloads to run sequentially, and browse, search, open, or share past downloads in the **History** tab.
- **Smart Seamless Split (`> 45 MB`):** Automatically splits oversized files into equal lossless parts using bundled `FFmpeg` (`-c copy`) for easy sharing on WhatsApp and Telegram.
- **Themes, 3 Languages & Share Intent:** Switch between **Dark / Light** themes and **Arabic (RTL)**, **English (LTR)**, and **French (LTR)**, or share links directly from YouTube/TikTok/Instagram into the app.
- **Auto Updates:** Automatically updates `yt-dlp` on startup and checks GitHub Releases for new app versions.

### Français
- **Suivi en direct & Notifications :** Carte de progression affichant **pourcentage (`%`)**, **vitesse**, **temps restant (ETA)** et **taille**, accompagnée d'une **notification Android en direct**.
- **Découpe de précision :** Curseur `RangeSlider` avec champs `HH:MM:SS`, boutons `-5s / +5s`, durée du clip et mode `Vidéo complète` (verrouillé pendant l'analyse ou en mode MP3).
- **Vidéo MP4 & Audio MP3 :** Téléchargez en MP4 (`360p`, `480p`, `720p`, `1080p`, `Max`) ou extrayez en `MP3` (`128k`, `192k`, `320k`).
- **Nom personnalisé, Ouvrir & Partager :** Modifiez le nom du fichier avant le téléchargement, puis ouvrez ou partagez le résultat en un clic.
- **File d'attente & Historique :** Ajoutez plusieurs tâches à la file et retrouvez vos téléchargements passés avec recherche, ouverture et partage.
- **Découpage intelligent (`> 45 Mo`) :** Divise automatiquement les fichiers volumineux sans perte (`FFmpeg -c copy`) pour WhatsApp et Telegram.
- **Thèmes, 3 langues & Partage direct :** Thème **Sombre / Clair**, **Arabe (RTL)**, **Anglais (LTR)**, **Français (LTR)** et réception directe des liens depuis le menu Partager.
- **Mises à jour automatiques :** Mise à jour automatique de `yt-dlp` au démarrage et vérification des nouvelles versions sur GitHub Releases.

### العربية
- **متابعة التحميل لحظياً + إشعار الهاتف:** بطاقة متابعة دائمة تعرض **النسبة المئوية (`%`)، سرعة التنزيل، الوقت المتبقي (`ETA`)، وحجم الملف**، مع **إشعار حي في شريط الإشعارات أعلى الهاتف**.
- **قصّ دقيق وسهل باللمس والكتابة:** شريط تحديد تفاعلي مع حقول `HH:MM:SS` قابلة للتعديل، أزرار `-5s / +5s`، عداد مدة المقطع، وخيار `الفيديو كاملاً` (تُقفل تلقائياً أثناء الفحص أو في وضع الصوت).
- **فيديو MP4 وصوت MP3:** تحميل الفيديو بدقات (`360p`، `480p`، `720p`، `1080p`، `الأعلى`) أو استخراج الصوت `MP3` مع اختيار الجودة (`128k`، `192k`، `320k`).
- **تعديل اسم الملف + فتح ومشاركة:** إمكانية تغيير اسم الملف قبل البدء، وأزرار **فتح الملف** و**مشاركة** فور انتهاء التحميل.
- **قائمة المهام والسجل:** تبويب **المهام** لتحميل عدة روابط بالتتابع، وتبويب **السجل** المحفوظ مع البحث والفتح والمشاركة.
- **التقسيم الذكي التلقائي (`> 45 MB`):** تقسيم الملفات الكبيرة تلقائياً إلى أجزاء متساوية بدون فقدان جودة عبر `FFmpeg` لتسهيل الإرسال على واتساب وتيليغرام.
- **الثيم الداكن/الفاتح، 3 لغات والمشاركة المباشرة:** تبديل فوري بين **العربية (RTL)** و**الإنجليزية** و**الفرنسية**، ثيم داكن وفاتح، واستقبال الروابط مباشرةً من زر المشاركة في الهاتف.
- **تحديثات تلقائية:** تحديث محرك `yt-dlp` تلقائياً عند فتح التطبيق، وفحص تحديثات التطبيق من GitHub Releases.

---

## 📲 Installation / التثبيت

1. Go to [Releases](https://www.google.com/search?q=..%2F..%2Freleases) and download the latest `.apk` file.
2. Open the `.apk` on your Android device and allow installation from unknown sources if prompted.
3. All downloads are saved in `Download/YTClipStudio`.

> **العربية:** افتح صفحة [Releases](https://www.google.com/search?q=..%2F..%2Freleases) وحمّل أحدث ملف `.apk`، ثم ثبّته على هاتفك (مع السماح بالتثبيت من هذا المصدر عند الطلب). تُحفظ جميع التنزيلات داخل `Download/YTClipStudio`.

---

## 🛠️ Build Automatically with GitHub Actions

This repository includes `.github/workflows/build-apk.yml` to compile the Android `.apk` automatically on every push (`Gradle 8.7`, `JDK 17`, `Android SDK 34`). Download the built APK from the **Actions → Artifacts** tab.

---

**Developer / Développeur / المطور:** Fares Assal — `© 2026`
