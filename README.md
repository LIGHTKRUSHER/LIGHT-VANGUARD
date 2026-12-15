# LIGHT-VANGUARD

## Android compatibility

The app supports Android 8.0 (API 26) and newer. Android compatibility is controlled by `minSdk` in `app/build.gradle.kts`; Gradle itself is a build tool and is not installed on users' phones.

The project builds with JDK 17, Gradle 8.7, Android Gradle Plugin 8.6.1, and compile SDK 35. Shizuku-dependent controls also require a compatible Android version, device implementation, and active Shizuku permission; no system-level tweak can be guaranteed on every phone.

## Update download sources

The in-app updater checks GitHub Releases for the latest version. To offer a MediaFire option for a release, include its HTTPS file page URL in the release description using this marker:

```text
<!-- update-download:mediafire -->
https://www.mediafire.com/file/FILE_ID/FILE_NAME.apk/file
<!-- /update-download:mediafire -->
```

The updater only accepts `mediafire.com` file URLs. Without a valid marker, it offers the GitHub APK download only. The MediaFire option opens the file page in the user's browser; the user may need to tap MediaFire's download button there.
