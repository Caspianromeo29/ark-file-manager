# Architecture

MVVM with a repository layer. ViewModels expose `StateFlow`; Compose screens render that state.

```
app/src/main/java/com/ark/filemanager/
├── ArkApplication.kt        Image loader setup
├── MainActivity.kt          Entry point
├── data/model/              File and storage models
├── data/repository/         File system operations
├── navigation/              Navigation graph
├── service/                 Foreground operation service
├── ui/theme/                Colours, type, shapes, theme
├── ui/screens/              onboarding, home, browse, Category,
│                            search, ImageViewer, vault, settings
├── utils/                   Preferences, permissions, file helpers
└── vault/                   Encryption and vault storage
```

## Data flow

`Screen -> ViewModel -> Repository -> File system`

`ClipboardViewModel` is shared across the navigation graph so copy and cut persist between folders.

## Vault storage

- Encrypted files: app private storage, `vault/<uuid>.ark`
- Format: 12-byte IV, then ciphertext and GCM authentication tag
- Index: `vault_meta.json` in app private storage
