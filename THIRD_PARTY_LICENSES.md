# Third-Party Open Source Licenses

This application uses a proprietary Pure Kotlin chess engine (`com.example.bot.*`). All GPLv3 / Stockfish 17 native sources, JNI wrappers, and external NNUE files have been removed from this project.

The remaining third-party libraries and font assets included in the project are licensed under permissive open-source licenses:

## Runtime Libraries & Frameworks
- **AndroidX (`core-ktx`, `activity-compose`, `lifecycle-*`, `compose-*`, `material3`, `material-icons-*`, `room-*`)**
  - License: Apache License 2.0
- **Kotlin Coroutines (`kotlinx-coroutines-android`, `kotlinx-coroutines-core`)**
  - License: Apache License 2.0
- **Kotlin Symbol Processing (`com.google.devtools.ksp`)**
  - License: Apache License 2.0

## Bundled Fonts (`app/src/main/res/font/`)
- **Vazirmatn (`vazirmatn.ttf`)**
  - License: SIL Open Font License 1.1 (OFL-1.1)
- **JetBrains Mono (`jetbrains_mono.ttf`)**
  - License: SIL Open Font License 1.1 (OFL-1.1)

## Test-Only Dependencies (`testImplementation` — not packaged in release APK)
- **Robolectric** — MIT License
- **JUnit 4** — Eclipse Public License 1.0 (EPL-1.0)
- **AndroidX Test (`core`, `junit`) & `kotlinx-coroutines-test`** — Apache License 2.0
