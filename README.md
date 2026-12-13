<div align="center">

# Ark File Manager

**Your Files, Your Rules.**

A privacy-first Android file manager built with Kotlin and Jetpack Compose.
No ads. No analytics. No internet permission.

![Platform](https://img.shields.io/badge/Platform-Android%208.0%2B-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.0.0-7F52FF?logo=kotlin&logoColor=white)
![Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)
![Architecture](https://img.shields.io/badge/Architecture-MVVM-7C5CFC)
![Version](https://img.shields.io/badge/Version-1.0.0-00F0C8)
![License](https://img.shields.io/badge/License-Apache%202.0-blue)

</div>

## Highlights

- **Storage dashboard** with an animated ring chart, category breakdown and recent files
- **Full file browser** with breadcrumbs, list and grid views, sorting and multi-select
- **File operations:** copy, cut, paste, rename, delete, share and new folder
- **Search** across storage with type filters
- **Image viewer** with swipe and pinch-to-zoom
- **Secret Vault** with AES-256-GCM encryption, PIN and fingerprint unlock
- **Private by design:** the app declares no `INTERNET` permission

See the full list in [docs/FEATURES.md](docs/FEATURES.md).

## Tech stack

| Area | Choice |
|---|---|
| Language | Kotlin 2.0.0 |
| UI | Jetpack Compose, Material 3, Navigation Compose |
| Architecture | MVVM, Repository, Coroutines, StateFlow |
| Images | Coil (including video thumbnails) |
| Security | Android Keystore, AndroidX Biometric |
| SDK | Min 26, Target 35, Compile 35 |
| Build | Android Gradle Plugin 8.6.0, JDK 17 |

## Getting started

```bash
git clone https://github.com/Caspianromeo29/ark-file-manager.git
cd ark-file-manager
./gradlew assembleDebug
```

Open the project in Android Studio and run the `app` configuration on a device or emulator.

## Permissions

| Permission | Purpose |
|---|---|
| `MANAGE_EXTERNAL_STORAGE` | File management on Android 11 and newer |
| `READ_EXTERNAL_STORAGE`, `WRITE_EXTERNAL_STORAGE` | Storage access on older Android versions |
| `READ_MEDIA_IMAGES`, `READ_MEDIA_VIDEO`, `READ_MEDIA_AUDIO` | Media access on Android 13 and newer |
| `USE_BIOMETRIC` | Fingerprint unlock for the vault |
| `VIBRATE` | Haptic feedback |
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_DATA_SYNC` | Reserved for background file operations |

## Known limitations

- `Android/data` and `Android/obb` are not listed inside the app; it hands off to the system file manager.
- Settings toggles for theme, dynamic colour, grid view, hidden files and haptics are not yet saved or applied.
- Pasting a file into the folder it was copied from can empty the file.
- Paste and move overwrite files with the same name without asking.
- The vault does not re-lock when you leave it; it stays open until the app process ends.
- The foreground file operation service is not yet connected to copy, move or delete.

## Documentation

- [Features](docs/FEATURES.md)
- [Architecture](docs/ARCHITECTURE.md)
- [Privacy Policy](PRIVACY.md)
- [Security](SECURITY.md)
- [Changelog](CHANGELOG.md)
- [Contributing](CONTRIBUTING.md)
- [Code of Conduct](CODE_OF_CONDUCT.md)

## License

Licensed under the [Apache License 2.0](LICENSE). The bundled Nunito font is under the [SIL Open Font License](third_party/Nunito-OFL.txt).
