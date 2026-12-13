# Contributing

1. Create a branch from `main`: `feature/name` or `fix/name`.
2. Keep changes small and focused. Add to core logic rather than rewriting it.
3. Follow the official Kotlin code style.
4. Build with `./gradlew assembleDebug` and test on a device.
5. Open a pull request describing what changed and how you tested it.

Never commit keystores, passwords, `local.properties` or build output.

New dependencies must not add network access, ads or tracking.
