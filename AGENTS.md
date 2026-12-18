# AGENTS.md

A Coffee Notes application, which helps the user to track and rate the coffees they had and also track the recipes they used to brew particular coffee.
One Kotlin Multiplatform codebase, compiled to Android / iOS.

## Project structure
- `shared/`     — shared business logic, **contains no UI**
- `composeApp/` — Compose Multiplatform UI (all platforms share one set of screens)
- `androidApp/` — Android shell (Activity / Application / manifest)
- `iosApp/`     — iOS shell (Xcode project / SwiftUI entry point)

## Build and test
- Full build:             `./gradlew build`
- Shared module compile:  `./gradlew :shared:compileKotlinMetadata`
- Install to Android:     `./gradlew :androidApp:installDebug`
- iOS framework:          `./gradlew :shared:linkDebugFrameworkIosSimulatorArm64`

## Hard rules (violating these breaks compilation on every target)
1. `java.*`, `android.*`, `platform.*` are **forbidden** in `commonMain`
2. All platform differences go through `expect` / `actual`, never `if (isAndroid)`
3. **Do not copy the logic for iOS** — that throws away the point of using KMP
4. New dependencies go into `gradle/libs.versions.toml` first; modules reference only the alias, **never hardcode a version**
5. After changing `commonMain`, it must still compile for both Android and iOS
