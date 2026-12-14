# Castro Player — Android 1.0 source edition

A native Android IPTV client for Android 7.0+ (API 24). Connect to your own authorized IPTV subscription. No content is bundled. Native networking avoids browser CORS restrictions; playback uses AndroidX Media3. Source version only: no APK has been compiled or device-tested in the authoring environment.

## Build an APK on Windows / macOS / Linux
1. Install Android Studio: https://developer.android.com/studio . Install Android SDK Platform 35 and Build Tools 35.0.0 through SDK Manager. Use JDK 17.
2. Extract this ZIP, open its project directory in Android Studio and let Gradle sync. The project pins Android Gradle Plugin 8.7.3 and requires Gradle 8.9. If asked for a Gradle distribution, choose 8.9. There is no Gradle wrapper binary bundled. You can also install Gradle 8.9 from https://gradle.org/releases/ and run `gradle wrapper --gradle-version 8.9` in the project before opening it.
3. Choose Build > Generate App Bundles or APKs > Generate APKs (menu names can vary), or run `gradle assembleDebug` from the project directory with SDK configured.
4. The debug-signed APK is `app/build/outputs/apk/debug/app-debug.apk`. Copy it to the device, open it and allow installation from your trusted file manager if Android prompts. For production distribution, use a private release signing key instead.

## Alternative: GitHub Actions
Create your own repository on GitHub and commit the contents of this project, including the hidden `.github/workflows/android.yml` file. Push to `main` or run the workflow manually from Actions. The workflow installs SDK 35 and Gradle 8.9 and runs `assembleDebug`. If the build succeeds, download the Castro-Player-Android artifact, unzip it, and install the APK. The workflow has not been executed here. Do not put subscription credentials in the repository.

## Features
- Xtream server URL, username and password; M3U URL and local playlist import through system file picker.
- Live TV, VOD and series episodes via Xtream; M3U categorization where recognizable.
- Native HLS, MPEG-TS and supported VOD/DASH playback, search, groups, favorites, retry, fullscreen and an explicit HLS/TS toggle for Xtream live streams.
- Credentials are kept only in memory, not saved. Favorites are stored as hashed identifiers and appear as catalogs are loaded. HTTP is permitted for older providers; use HTTPS whenever available because HTTP exposes credentials and traffic. No external analytics or relay.

## Limitations
No EPG, channel artwork, multi-screen, account persistence, Android TV launcher integration, casting, or PiP in this initial native version. Provider-specific APIs, file formats, DRM, codec compatibility and live playback are not verified. No device/emulator or Android build tools were available. This project is provided for building and testing, not as a tested binary.
