# Coffee Notes

This is a Kotlin Multiplatform app targeting Android and iOS.
The iOS simulator target requires Apple silicon; Intel simulators are not
supported by the current Compose Multiplatform release. Android builds require
JDK 17 or newer and Android SDK 37.1.

It's created to track Coffee recipes for home baristas.
All data is stored locally on the device. No cloud sync or account system.

## Download an Android build

The **Android debug APK** GitHub Actions workflow builds an installable debug APK
for pushes and pull requests targeting `master`. You can also start it manually
from the repository's **Actions** tab using **Run workflow**.

Open a successful workflow run and download **CoffeeNotes-debug-&lt;run number&gt;**
from **Artifacts**. Extract the ZIP and install the APK on an Android device
(Android 7.0 / API 24 or newer). You may need to allow installing apps from
unknown sources. Artifacts are retained for 30 days.

# Technologies used:
- Kotlin Multiplatform
- Jetpack Compose for Android UI
- Room for local database
- [Navigation Compose](https://www.jetbrains.com/help/kotlin-multiplatform-dev/compose-navigation.html) for navigation and lifecycle-aware screen management
- [Koin](https://github.com/InsertKoinIO/koin) for dependency injection
- [FileKit](https://github.com/vinceglb/FileKit) for crossplatform file operations, camera and gallery
- [Kermit](https://github.com/touchlab/Kermit) for logging

### Existing functions are:
- View coffee list
- Search/Add/Edit/Delete coffee
- Add a coffee photo from the camera or gallery, with cropping, and replace or remove it
- View coffee recipes
- Add/Edit/Duplicate/Delete recipe for existing coffee
- Export/Import database file for backup purposes

### Video demo:
https://github.com/user-attachments/assets/eba8b283-b8d0-4607-9846-672783f3b5ba
