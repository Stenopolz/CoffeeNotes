# iosApp/ — iOS shell (Xcode project)

## Important: this is not built with Gradle
- This is an Xcode project. **Do not try to build it with gradlew**
- After changing code in shared/, run this first:
  `./gradlew :shared:linkDebugFrameworkIosSimulatorArm64`
  so Xcode picks up the new framework, then Run from Xcode

## The Swift side is glue only
- Lifecycle, permission requests, navigation containers
- Business logic **always goes back to shared**. Never rewrite it in Swift

## Common traps
- Missing permission description in Info.plist: only fails at runtime on the simulator, Xcode says nothing
- After changing framework exports, Clean Build Folder
- Kotlin sealed classes must be exhaustively switched on in Swift (write every branch, no default)
- 