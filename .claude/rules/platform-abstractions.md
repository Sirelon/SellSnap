---
paths:
  - "composeApp/src/commonMain/kotlin/**/camera/**"
  - "composeApp/src/commonMain/kotlin/**/datastore/**"
  - "composeApp/src/commonMain/kotlin/**/features/media/**"
  - "composeApp/src/commonMain/kotlin/**/features/seller/drafts/**"
  - "composeApp/src/commonMain/sqldelight/**"
  - "composeApp/src/dataStoreMain/**"
  - "composeApp/build.gradle.kts"
  - "gradle/libs.versions.toml"
  - "iosApp/**"
---

# Platform abstractions

- Camera launcher uses expect/actual style placement under `camera/`.
- Image conversion is platform-specific under `features/media/ImageFormatConverter.*`.
- Datastore abstraction lives under `datastore/KeyValueStore*`.
- Drafts are stored with SQLDelight (schema in `composeApp/src/commonMain/sqldelight/`, generated `SellSnapDatabase`). The drivers per platform and `SqlDelightDraftsRepository` live under `features/seller/drafts/data/`; the repository is in `dataStoreMain`, where `Dispatchers.IO` is not visible, so it runs on `Dispatchers.Default`. The web targets use `InMemoryDraftsRepository`. The iOS framework is static, so it carries no `-lsqlite3` of its own; the app links sqlite3 because the FirebaseAnalytics package declares it. Room is unavailable until a KSP release exists for the project's Kotlin version.
- **Firebase on iOS comes through Gradle, never through Xcode.** The GitLive modules carry `firebase-ios-sdk` as SwiftPM metadata; the Kotlin plugin generates `iosApp/KotlinMultiplatformLinkedPackage/` from it, and that package is the only one `iosApp.xcodeproj` links. A Firebase product added by hand in Xcode puts a second Firebase beside it. A product without a GitLive module (App Check) goes into `swiftPMDependencies` in `composeApp/build.gradle.kts`. The generated package carries the GitLive version in its folder names, so a GitLive bump is not a one-line change: run `XCODEPROJ_PATH="$PWD/iosApp/iosApp.xcodeproj" ./gradlew :composeApp:integrateLinkagePackage`, build iOS, and commit that package, `.swiftpm-locks/` and the Xcode `Package.resolved`. The task rewrites `project.pbxproj` without its comments; when the project already links the package, restore that file with git.
- Platform checks are centralized in `shared/.../platform/PlatformTargets.kt`.
