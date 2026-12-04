# Novera

Novera is an Android app for finding and reading novels. Readers can save stories to reading lists, pick up where they left off, and leave comments on chapters. Writers can create novels, upload covers, and publish chapters from the same app.

The app uses Kotlin and Jetpack Compose. Firebase Authentication handles accounts, Cloud Firestore stores profiles and novel data, and Firebase Realtime Database keeps chapter comments in sync. Cloudinary handles cover and profile image uploads.

## Run locally

1. Open the repository in Android Studio. Install Android SDK 36 and use [JDK 17 for Gradle](https://developer.android.com/build/releases/agp-8-10-0-release-notes#compatibility).
2. For your own development backend, register `edu.bluejack24_2.novera` in Firebase, enable Email/Password authentication, and set up Firestore and Realtime Database. Put your project's `google-services.json` in `app/`.
3. For image uploads, add `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_COVER_PRESET`, and `CLOUDINARY_PROFILE_PRESET` to the root `local.properties`. Create separate [unsigned development presets](https://cloudinary.com/documentation/upload_presets) for covers and profile pictures, with the destination folder and file restrictions set in each preset.
4. To try email on a debug build, set `SMTP_USERNAME`, `SMTP_PASSWORD`, and `SECRET_KEY` in `local.properties` using a test account. The app expects `SMTP_PASSWORD` in its existing AES-encrypted Base64 format. Debug APKs embed these values. Serving registration and reset emails in a release requires a server-side mail implementation.
5. Sync Gradle and run the `app` configuration on an emulator or device running Android 11 (API 30) or later.

To build a debug APK from the repository root, run `./gradlew :app:assembleDebug` on macOS or Linux, or `.\gradlew.bat :app:assembleDebug` in PowerShell.

## Where to start

- [Explore screen](app/src/main/java/edu/bluejack24_2/novera/view/ExploreScreen.kt) for browsing and searching for novels.
- [Chapter reader](app/src/main/java/edu/bluejack24_2/novera/view/ReadChapterScreen.kt) for reading and commenting.
- [Novel repository](app/src/main/java/edu/bluejack24_2/novera/repository/NovelRepository.kt) for chapter data, reading lists, and progress tracking.
