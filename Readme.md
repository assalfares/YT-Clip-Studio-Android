# YT Clip Studio — Android (v1.1)

A native Android video & audio downloader and clipper powered by **yt-dlp** (`youtubedl-android`) and **FFmpeg**, built with **Kotlin** and **Jetpack Compose** — download from **1,000+ websites**, trim segments visually, smart-split large files (`> 45 MB`), and extract MP3 audio directly on your phone.

> **Français :** Application Android native de téléchargement et de découpe vidéo/audio propulsée par **yt-dlp** et **FFmpeg**, conçue en **Kotlin** et **Jetpack Compose** : téléchargez depuis **plus de 1 000 sites**, découpez vos clips visuellement, divisez automatiquement les gros fichiers (`> 45 Mo`) et extrayez l'audio en MP3.

> **العربية:** تطبيق أندرويد أصلي لتحميل الفيديوهات والصوتيات وقصّها وتقسيمها، مبني بـ **Kotlin** و**Jetpack Compose** ومدعوم بمحركي **yt-dlp** و**FFmpeg** — يدعم التحميل من **أكثر من 1000 موقع**، القصّ التفاعلي، التقسيم الذكي (`> 45 MB`)، واستخراج الصوت بصيغة MP3 مباشرةً على هاتفك.

---

## 🌐 Supported Sites / Sites supportés / المواقع المدعومة

Powered by **yt-dlp**, the app supports **1,000+ websites**, including:
- **Video:** YouTube, YouTube Shorts, Vimeo, Dailymotion, Twitch, Kick, Bilibili, Rumble
- **Social Media:** TikTok, Instagram (Reels / Posts), Facebook, X (Twitter), Reddit, Threads, Pinterest
- **Audio:** SoundCloud, Bandcamp, Mixcloud, YouTube Music

*(Full list: [yt-dlp supported sites](https://www.google.com/search?q=https%3A%2F%2Fgithub.com%2Fyt-dlp%2Fyt-dlp%2Fblob%2Fmaster%2Fsupportedsites.md))*

---

## ✨ Features / Fonctionnalités / المميزات

### English
- **Share Directly to App:** Share any video link from YouTube, TikTok, or Instagram directly into **YT Clip Studio** via Android's Share menu.
- **Auto Link Inspector:** Automatically fetches video title, channel, and duration as soon as a link is pasted or shared.
- **MP4 Video & MP3 Audio:** Download MP4 videos (`360p`, `480p`, `720p`, `1080p`, `Best`) or extract full-length `MP3` audio.
- **Interactive Clipping:** Visual `RangeSlider` scrubber with `Full Video` mode, automatically locked while fetching or in `Audio MP3` mode.
- **Smart Seamless Split (`> 45 MB`):** Automatically splits oversized downloads into equal lossless parts using bundled `FFmpeg` (`-c copy`) for easy sharing on WhatsApp and Telegram.
- **3 Languages with RTL/LTR:** Instant switching between **Arabic (RTL)**, **English (LTR)**, and **French (LTR)**.
- **Auto Update Check & Engine Updater:** Checks GitHub Releases on launch for new app versions and includes an in-app `yt-dlp` updater.
- **Downloads Folder:** Saves directly to `Download/YTClipStudio` and scans media automatically.

### Français
- **Partage direct :** Partagez un lien depuis YouTube, TikTok ou Instagram directement vers **YT Clip Studio** via le menu Partager d'Android.
- **Analyse automatique :** Récupère automatiquement le titre, la chaîne et la durée dès qu'un lien est collé ou partagé.
- **Vidéo MP4 & Audio MP3 :** Téléchargez en MP4 (`360p`, `480p`, `720p`, `1080p`, `Max`) ou extrayez l'audio complet en `MP3`.
- **Découpe interactive :** Curseur visuel `RangeSlider` avec option `Vidéo complète`, verrouillé automatiquement pendant l'analyse ou en mode MP3.
- **Découpage intelligent (`> 45 Mo`) :** Divise automatiquement les fichiers volumineux sans réencodage (`FFmpeg -c copy`) pour les partager facilement sur WhatsApp et Telegram.
- **3 langues (RTL/LTR) :** Bascule instantanée entre **Arabe (RTL)**, **Anglais (LTR)** et **Français (LTR)**.
- **Mises à jour intégrées :** Vérification automatique des nouvelles versions sur GitHub Releases au démarrage + mise à jour intégrée de `yt-dlp`.

### العربية
- **المشاركة المباشرة للتطبيق:** شارك أي رابط من تطبيقات يوتيوب أو تيك توك أو إنستغرام مباشرةً إلى **YT Clip Studio** عبر زر المشاركة في أندرويد.
- **فحص تلقائي للروابط:** يجلب عنوان الفيديو والقناة والمدة تلقائياً فور لصق الرابط أو مشاركته.
- **فيديو MP4 وصوت MP3:** تحميل الفيديو بدقات (`360p`، `480p`، `720p`، `1080p`، `الأعلى`) أو استخراج الصوت `MP3` كاملاً.
- **شريط قصّ تفاعلي:** شريط تحديد البداية والنهاية مع خيار `الفيديو كاملاً` وقفل أدوات القص أثناء الفحص أو في وضع الصوت.
- **التقسيم الذكي التلقائي (`> 45 MB`):** تقسيم الملفات الكبيرة تلقائياً إلى أجزاء متساوية بدون فقدان جودة عبر `FFmpeg` لتسهيل إرسالها عبر واتساب وتيليغرام.
- **دعم 3 لغات:** تبديل فوري بين **العربية (RTL)** و**الإنجليزية (LTR)** و**الفرنسية (LTR)**.
- **تحديثات تلقائية:** فحص تلقائي لإصدارات التطبيق الجديدة على GitHub Releases عند الفتح، مع زر لتحديث محرك `yt-dlp` من داخل التطبيق.
- **مجلد الحفظ:** يحفظ الملفات مباشرةً في `Download/YTClipStudio` مع إظهارها فوراً في المعرض ومدير الملفات.

---

## 📲 Installation / التثبيت

1. Go to [Releases](https://www.google.com/search?q=..%2F..%2Freleases) and download the latest `.apk` file.
2. Open the `.apk` on your Android device and allow installation from unknown sources if prompted.
3. All downloads are saved in `Download/YTClipStudio`.

> **العربية:** افتح صفحة [Releases](https://www.google.com/search?q=..%2F..%2Freleases) وحمّل أحدث ملف `.apk`، ثم ثبّته على هاتفك (مع تفعيل السماح بالتثبيت من هذا المصدر عند الطلب). تُحفظ جميع التنزيلات داخل `Download/YTClipStudio`.

---

## 🛠️ Build Automatically with GitHub Actions

This repository includes `.github/workflows/build-apk.yml` to compile the Android `.apk` automatically on every push (`Gradle 8.7`, `JDK 17`, `Android SDK 34`). Download the built APK from the **Actions → Artifacts** tab.

---

**Developer / Développeur / المطور:** Fares Assal — `© 2026`
