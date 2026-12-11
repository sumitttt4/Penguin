# 🐧 Penguin Launcher

A native Android home-screen launcher (Kotlin + Jetpack Compose) that lets you make
any phone look like **Pixel**, **One UI (Samsung)**, **Stock Android**, or a frosted **Glass** look —
and then tweak every detail.

## Features

- **4 style presets** — each changes the clock widget, search bar position, dock, drawer and icon shape
  - **Pixel** – "at a glance" date, Material You colours, pill search bar under the dock
  - **One UI** – big bold centred clock, squircle icons, roomy 4-column grid
  - **Stock** – clean AOSP look, system icon shapes, search on top
  - **Glass** – ultra-thin oversized clock, frosted dock and search, label-free icons
- **Icon shapes** – circle, squircle, rounded, teardrop, pebble or the system shape (works on every adaptive icon)
- **Themed icons** (Android 13+) – monochrome icons tinted to your colours, like Pixel
- **Material You** – colours from your wallpaper (Android 12+), or pick an accent colour
- **App drawer** – swipe up anywhere, instant search, "Suggested" apps based on what you open most,
  web search fallback; swipe down at the top to close
- **Home & dock** – long-press any app → add to home/dock, reorder, app shortcuts, app info, uninstall
- **Gestures** – swipe up for apps, swipe down for notifications, long-press empty space to customise,
  tap the clock to open alarms
- Grid columns (3–6), icon size, labels, 24-hour clock, light/dark/auto
- Work profile apps supported

### Lock screen & notifications

- **Penguin lock screen** (optional) – appears when you wake the phone, matching your style:
  Pixel's giant two-line clock, One UI's bold centred clock, etc.
  - **Music player** with album art, progress and play/pause/skip for any music app
    (Spotify, YouTube Music, etc.), with the blurred album art as the background
  - **Notifications** as rounded cards – tap to open (after unlocking), swipe to dismiss, "Clear all"
  - Flashlight and camera shortcuts, swipe up to unlock → your normal PIN / fingerprint
- **Now playing on home** – compact music controls under the clock
- **Notification dots** on app icons

Turn these on in *Customise → Lock screen & notifications* and tap each "Allow …" button once.
The Penguin lock screen sits on top of the system lock screen, so your phone stays exactly as secure.

## Install on your phone

1. Every push builds an APK with GitHub Actions. Open the repo's **Releases → latest** on your phone
   and download `penguin-launcher.apk` (or grab it from the **Actions** run's artifacts).
2. Open it and allow "Install unknown apps" for your browser/files app when asked.
3. Press the **Home** button and choose **Penguin Launcher → Always**
   (or Settings → Apps → Default apps → Home app).
4. Long-press an empty spot on the home screen to pick a style.

To go back to your old launcher, change the Home app in Settings again.

## Build it yourself

Requires JDK 17+ and the Android SDK (API 35).

```bash
./gradlew assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

`keystore/penguin-debug.jks` is a public debug key (password `penguin`) so that every build
can be installed over the previous one. Use your own key if you ever publish the app.

## Project layout

```
app/src/main/java/com/penguin/launcher/
├── MainActivity.kt          – home activity (HOME intent)
├── LauncherViewModel.kt     – app list, home/dock pins, first-run defaults
├── LauncherActions.kt       – launching apps, shortcuts, system screens
├── data/                    – settings store, installed-app repository, icon cache
├── notifications/           – notification + music listener (NotificationListenerService)
├── lock/                    – Penguin lock screen activity and UI
└── ui/
    ├── LauncherScreen.kt    – home screen, gestures, dock
    ├── AppDrawer.kt         – swipe-up app drawer with search
    ├── SettingsSheet.kt     – customisation sheet
    ├── components/          – app icon/tile, clock widgets
    └── theme/               – style presets, colours, icon shapes
```
