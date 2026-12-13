<div align="center">

# Ark File Manager

**Your Files, Your Rules.**

A privacy-first Android file manager built with Kotlin and Jetpack Compose.
No ads. No analytics. No internet permission.

![Platform](https://img.shields.io/badge/Platform-Android%208.0%2B-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.0.0-7F52FF?logo=kotlin&logoColor=white)
![Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)
![Architecture](https://img.shields.io/badge/Architecture-MVVM-7C5CFC)
![Version](https://img.shields.io/badge/Version-1.1.1-00F0C8)
![License](https://img.shields.io/badge/License-Apache%202.0-blue)

[**Download**](https://github.com/Caspianromeo29/ark-file-manager/releases) · [**Secret Vault Guide**](docs/VAULT.md) · [**All Features**](docs/FEATURES.md)

</div>

## Screenshots

<div align="center">

<p>
<img src="https://github.com/user-attachments/assets/4b6133a4-301e-4921-b277-02cdf8d2c8c5" width="180" alt="Ark File Manager screenshot 1">
<img src="https://github.com/user-attachments/assets/a513cb66-4955-457b-8e6c-cad2d07d6e57" width="180" alt="Ark File Manager screenshot 2">
<img src="https://github.com/user-attachments/assets/4bca4004-9dd9-4bd4-bc97-808e92dcc9fd" width="180" alt="Ark File Manager screenshot 3">
<img src="https://github.com/user-attachments/assets/acfc0405-f347-4e11-b766-1b9183f29f39" width="180" alt="Ark File Manager screenshot 4">
<img src="https://github.com/user-attachments/assets/7ad0222b-601e-490c-8dfe-3c85e82e02d6" width="180" alt="Ark File Manager screenshot 5">
</p>
<p>
<img src="https://github.com/user-attachments/assets/3ce7a878-2ae4-418e-876e-3a4fb3346d30" width="180" alt="Ark File Manager screenshot 6">
<img src="https://github.com/user-attachments/assets/c51af8a7-4603-4de2-a8a0-37e10dc885ce" width="180" alt="Ark File Manager screenshot 7">
<img src="https://github.com/user-attachments/assets/5f2bed44-61e5-4ca3-849e-eeb3ff50675b" width="180" alt="Ark File Manager screenshot 8">
<img src="https://github.com/user-attachments/assets/0ebf58b1-c40b-46af-8deb-fe5c9f48738e" width="180" alt="Ark File Manager screenshot 9">
<img src="https://github.com/user-attachments/assets/134dec04-8540-4cbd-9881-221061f82f78" width="180" alt="Ark File Manager screenshot 10">
</p>

</div>

## Secret Vault

A hidden, encrypted space for your private files.

1. **Open:** tap the **Ark** title on Home **5 times**.
2. **Add:** inside the vault tap **+**, long-press a file, then **Move to Vault**.
3. **Stay private:** a wrong PIN shows an empty vault.

[Read the full vault guide](docs/VAULT.md), including what happens if you uninstall.

## Find your way

| I want to | Do this |
|---|---|
| Copy or move files | Open **Browse**, long-press to select, then copy or cut |
| Rename or share a file | Long-press it or tap **⋮** in list view |
| Find a file | Open **Search** and type at least two letters |
| See all photos, videos or documents | Tap a category on **Home** |
| Hide a file | Use the [Secret Vault](docs/VAULT.md) |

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
- The foreground file operation service is not yet connected to copy, move or delete.

## Documentation

- [Secret Vault Guide](docs/VAULT.md)
- [Features](docs/FEATURES.md)
- [Architecture](docs/ARCHITECTURE.md)
- [Privacy Policy](PRIVACY.md)
- [Security](SECURITY.md)
- [Changelog](CHANGELOG.md)
- [Contributing](CONTRIBUTING.md)
- [Code of Conduct](CODE_OF_CONDUCT.md)

## License

Licensed under the [Apache License 2.0](LICENSE). The bundled Nunito font is under the [SIL Open Font License](third_party/Nunito-OFL.txt).
