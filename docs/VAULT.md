# Secret Vault Guide

A hidden, encrypted space inside Ark File Manager for your private files.

## 1. Open the vault

On the **Home** screen, tap the **Ark** title **5 times** quickly. There is no menu entry or icon.

## 2. Set it up (first time only)

1. Tap **Set Up Vault**.
2. Enter a 6-digit PIN, then enter it again.
3. Optionally turn on fingerprint unlock. The PIN keeps working.

## 3. Add files

Files are added **only from inside the vault**. The normal file browser has no vault option.

1. In the vault, tap **+**.
2. Browse to the file, using the list view.
3. **Long-press** the file (or tap **⋮**).
4. Tap **Move to Vault**.

The file is encrypted and the original is removed. Files are added one at a time; folders cannot be added.

## 4. View and manage files

| To | Do this |
|---|---|
| View a photo | Tap it. Pinch to zoom. Photos up to 50 MB; screenshots are blocked in the viewer. |
| Take a file out | Long-press or tap **⋮**, then **Export to Downloads** |
| Remove a file for good | Long-press or tap **⋮**, then **Delete Forever** |

Videos and documents must be exported before you can open them.

## Privacy features

- **Decoy vault:** a wrong PIN opens an empty vault with no error message.
- **Auto-lock:** the vault locks when you leave it or the app goes to the background.
- **Encryption:** AES-256-GCM with a key held in Android Keystore.

## Before you rely on it

> [!WARNING]
> Uninstalling the app or clearing its data **permanently destroys** everything in the vault. Export your files first. There is no PIN recovery.

- Keep another copy of anything important.
- Do not add files while in the decoy (empty) vault: they are stored in your real vault.

See [Security](../SECURITY.md) for the current limitations.
