# APK Origin Scanner

Android app to inspect installed applications and the installer package recorded by Android.

## Current prototype
- Lists installed apps, package names, versions, and recorded installer.
- Filters by app name, package ID, or source.
- Shows basic install details and system/user app classification.
- Runs locally; this prototype does not request internet access.

## Important limitations
Android's installer metadata is not a guaranteed record of the original download website or human-readable source. It may identify an intermediary installer, may be absent, or may be changed by the installation path. "Unknown" does not prove an app is unsafe, and a named installer does not prove an APK is safe.

The app requests QUERY_ALL_PACKAGES so it can inspect installed packages. Google Play restricts broad package visibility; publication would require a valid policy justification and review. This is an early development build, not a security scanner.

## Build
Open this project in Android Studio with JDK 17 and Android Gradle Plugin-compatible Gradle 8.9. Allow Gradle sync, then build the app.
