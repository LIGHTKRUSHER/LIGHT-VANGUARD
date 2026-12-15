# LIGHT-VANGUARD

## Android compatibility

The app supports Android 8.0 (API 26) and newer. Android compatibility is controlled by `minSdk` in `app/build.gradle.kts`; Gradle itself is a build tool and is not installed on users' phones.

The project builds with JDK 17, Gradle 8.7, Android Gradle Plugin 8.6.1, and compile SDK 35. Shizuku-dependent controls also require a compatible Android version, device implementation, and active Shizuku permission; no system-level tweak can be guaranteed on every phone.