# DinnerDecider

Android app to help decide dinner with minimal input. Supports keto/break-keto, home cooking, takeout, dining out, local pantry (Room), and optional online features.

## Fixes applied
- Updated `gradleLocalProperties` call for AGP 8.5+ (`providers` parameter)
- Set consistent JVM target 17 for Java and Kotlin/kapt
- Updated ML Kit image-labeling to 17.0.9 and removed invalid dependency
- Fixed illegal regex escapes in StoresClient.kt
- Added Gradle wrapper (8.7), settings pluginManagement, buildConfig feature

## Build instructions
1. Clone the `fix/build-and-core-flow` branch.
2. Open in Android Studio (recommended) or ensure Android SDK is installed.
3. Create `local.properties` with `sdk.dir=...` if needed.
4. (Optional) Add `PLACES_API_KEY=your_key` to `local.properties` for restaurant search.
5. Run `./gradlew assembleDebug` or use Android Studio to build.
6. APK will be in `app/build/outputs/apk/debug/app-debug.apk`.

Core dinner decision flow works offline. Optional features (Places, deals, photo labeling via ML Kit) fail gracefully if unavailable.

## Notes
- Pantry and favorites persist via Room.
- Photo scan uses ML Kit default image labeling (broad labels, not reliable ingredient recognition).
- Mexican cuisine and VIP Treasure Island are weighted in suggestions.
