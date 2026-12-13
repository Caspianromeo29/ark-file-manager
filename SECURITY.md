# Security Policy

## Supported versions

| Version | Supported |
|---|---|
| 1.1.x | Yes |

## Reporting a vulnerability

Contact the maintainer privately through GitHub. Please do not post exploit details publicly.

## Vault design

- File contents are encrypted with AES-256-GCM using a key held in Android Keystore.
- The PIN is stored as a salted SHA-256 hash.
- The vault locks when you leave it or the app goes to the background.

## Current limitations

The vault has not been independently audited. Do not rely on it as the only copy of important files.

- A six-digit PIN hashed with a single SHA-256 round can be brute-forced if the hash is extracted.
- There is no limit on PIN attempts.
- Files added while the decoy vault is open are stored in the real vault.
- File names and sizes in the vault index are not encrypted.
- The encryption key is tied to the device install: uninstalling the app or clearing its data destroys the vault.
