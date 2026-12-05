# StreamNest — native Android prototype

A native Kotlin + Jetpack Compose starter app for a personal content library.

## Included
- Add a title, URL, and category (Video, Audio, Article, Reddit, Other)
- Persist saved items on-device with Preferences DataStore
- Search and category filters
- Tap a saved item to open it in the device's browser
- Remove saved items

## Not included yet
- Real Reddit OAuth/account connection
- Fetching/importing content from third-party services
- Downloading media files (requires source-specific APIs and rights-aware handling)
- Cloud sync, thumbnails, background playback, or a production database

## Open and run
1. Open this folder in Android Studio (recent stable version).
2. Let Gradle sync. Use JDK 17.
3. Run the `app` configuration on an Android emulator or device (Android 8.0 / API 26+).

This source project is a prototype starter; it has not been built or tested in an Android SDK environment here.


## Build APK with GitHub Actions
Every push to `main` that changes the Android app or Gradle files builds a debug APK. Open the repository's **Actions** tab, select **Build Android APK**, and download the `streamnest-debug-apk` artifact from a successful run. You can also use **Run workflow** to start a build manually.
