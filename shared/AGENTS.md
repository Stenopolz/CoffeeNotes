# shared/ — shared business logic

## What each source set is for
- `commonMain/` — platform-agnostic logic. Need a platform capability, declare it here with `expect` first
- `androidMain/` — the Android implementation of each `expect` (Android SDK / JVM APIs)
- `iosMain/`     — the iOS implementation of each `expect` (Kotlin/Native + Foundation)
- **Every new `expect` needs both `actual` implementations, in androidMain and iosMain**

## Directory conventions
- `data/`      — app level data objects
- `domain/`    — repositories and use cases
- `database/`    — database definition, entities and DAO
- `di/`  — dependency injection setup with Koin