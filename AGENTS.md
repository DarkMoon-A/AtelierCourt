# AGENTS.md — ATELIER COURT (Android Cloud-Build Edition)

## Environment & Build Context
- The user has NO local Android Studio installation and builds APKs exclusively via GitHub Actions (`ubuntu-latest`).
- You MUST bootstrap the entire Android Gradle project from scratch in Phase 1 (including `settings.gradle.kts`, root `build.gradle.kts`, `gradle.properties`, `app/build.gradle.kts`, `AndroidManifest.xml`, and `.github/workflows/build-apk.yml`).
- DO NOT rely on committing a binary `gradle/wrapper/gradle-wrapper.jar` file. Instead, configure `.github/workflows/build-apk.yml` to use `gradle/actions/setup-gradle@v4` with an explicit `gradle-version` matching AGP (e.g., AGP `8.7.2`, Kotlin `2.0.21`, Gradle `8.9`, JDK `17`), running `gradle testDebugUnitTest assembleDebug`.
- Use only stable, verified Maven Central / Google Maven dependency versions so GitHub Actions builds cleanly on the first try.

## Source of Truth
- Read `docs/PROJECT_SPEC.md` completely before writing any code.
- Reference documents in `docs/` (`体能与综合素质训练计划.docx` and `.pdf`) contain the user's baseline training plan and embedded hyperlinks.

## Strict Architecture & Aesthetic Guardrails
- Stack: Kotlin, Jetpack Compose, Material 3, Room, Hilt, Media3 ExoPlayer, android-youtube-player, WorkManager, Kotlinx Serialization.
- Theme: Strictly enforce **Gallery Minimalist White × Court Orange** (`#F7F6F2` canvas, `#FFFFFF` paper cards, `0.8dp #E4E1DA` hairline borders, `0.dp` card shadow elevation, `#E84E1B` primary accent kept under 10% screen area, max 1 solid orange CTA per screen). Never fall back to Material default purple/blue or heavy shadows.
- Typography: Enforce tabular figures (`fontFeatureSettings = "tnum"`) on all weights, reps, timers, protein grams, spark counts, and archive numbers.
- Data safety: Use soft delete (`isArchived = true`) for plans and exercises so historical workout logs are never broken.

## Delivery Rules
- Execute strictly ONE phase per task as defined in `docs/PROJECT_SPEC.md` Section 7.
- Keep commits clean, self-contained, and compilable after every single phase so GitHub Actions produces a valid installable `.apk` at the end of every phase.