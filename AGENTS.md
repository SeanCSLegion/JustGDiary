# JustGDiary Android guide

This repository contains the Android app. Treat the current Kotlin source, resources and tests as the behavior source of truth. The 2.x data model is a clean break from 1.x; do not claim that old databases or backup files migrate.

## Code map

- `app/src/main/java/com/cov/justdiary/app`: startup, Activity and dependency wiring.
- `data/`, `model/`, `service/`: persistence, domain types and platform services.
- `ui/root/` and `ui/<feature>/`: navigation, screens and feature ViewModels.
- `app/src/main/res/`: Android resources and translations.
- `app/src/test/`, `app/src/androidTest/`: local and device tests.
- `docs/README.md`: maintained documentation index.

## Change rules

1. Read the relevant screen guide and nearby implementation before changing behavior.
2. Keep composables focused on rendering and event wiring; put state transitions in ViewModels and persistence or OS work in repositories/services.
3. Respect Android lifecycle, configuration changes, back navigation, insets and changing window sizes. Never retain an Activity or view in a ViewModel.
4. Preserve the `com.cov.justdiary` application ID, current backup contract and monotonically increasing release `versionCode`. Make database migrations explicit and test destructive or data-moving behavior.
5. Add only referenced resources. Do not commit generated output, IDE state, signing material, `local.properties` or machine-specific Gradle configuration.
6. Update maintained documentation when behavior, architecture, build instructions or release requirements change. Keep comments tied to current code; remove obsolete issue IDs, milestones and dead document links.

## Build and release

- Build and signing instructions: `README.md` and `docs/release.md`.
- Version source: `version.properties`.
- Build: `./gradlew :app:assembleRelease`.
- Verify a release APK with `python3 tools/verify_release_apk.py <apk>`.
- Never publish an unsigned APK or an APK signed with a different key from the existing app. `keystore.properties.example` is the safe signing template.
