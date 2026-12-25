# Test Report – v2.9.4.1 Kotlin Compilation Fix

## Source changes
- `MainActivity.kt`: delegated Compose state `preview` is copied once to immutable `previewResult`; all null/bitmap/pageCount accesses in the preview card use the snapshot.
- `.github/workflows/android-debug.yml`: selects only the exact v2.9.4 source ZIP; duplicate/missing ZIPs fail early; source versionName/versionCode and Kotlin fix are checked before Gradle; `clean assembleDebug` is run; APK applicationId/versionName/versionCode and minimum size are validated; APK and SHA-256 are uploaded.

## Local verification
- `tools/check-v294-build-fix.py`: 20/20 passed.
- `tools/check-v293-layout.py`: 24/24 passed.
- `tools/test-page-format.sh`: passed.
- GitHub Actions workflow YAML parsed successfully.
- Source ZIP integrity test: passed.

## Gaya Surat regression scope
- Gaya 1 selector and standard metadata branch are present.
- Gaya 2 selector, centered title, number under title, date/signature positioning are present.
- Style persistence and restore in draft/archive JSON remain present.
- These are static source regression checks; rendered UI/PDF behavior has not been device-tested in this environment.

## Build status
- `gradle` executable and Android SDK are not installed in the current execution environment.
- Therefore local `clean assembleDebug`, APK size inspection, APK package/version inspection, and Android device installation tests were not run.
- GitHub Actions is configured to perform those checks once the exact v2.9.4 source ZIP and this workflow file are committed to the repository branch.
