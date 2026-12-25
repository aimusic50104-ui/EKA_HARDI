# Format Halaman v2.8.0 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [x]`) syntax for tracking.

**Goal:** Satukan geometri ukuran kertas, orientasi, dan margin agar pratinjau, PDF, cetak, arsip, dan backup konsisten.

**Architecture:** Tambahkan model geometri halaman Kotlin murni yang dapat diuji tanpa Android. Integrasikan model tersebut ke Compose preview, pembuatan PDF, dan Print Framework tanpa mengubah fitur surat lainnya.

**Tech Stack:** Kotlin 2.0.21, Jetpack Compose, Android PdfDocument, Android Print Framework.

**Spec:** `docs/superpowers/specs/2026-12-25-format-halaman-design.md`

## Global Constraints
- Margin valid: 0,0–5,0 cm inklusif; desimal titik dan koma diterima.
- Area isi minimum: lebar >120 pt dan tinggi >250 pt.
- Ukuran: F4 609×935 pt, A4 595×842 pt, Letter 612×792 pt.
- Fitur v2.7.0 harus tetap dipertahankan.
- Tidak menambah dependensi runtime.

## Review Focus
- Input margin kosong atau hanya tanda koma/titik harus ditolak dengan pesan validasi.
- Input negatif, lebih dari 5 cm, NaN, dan Infinity harus ditolak.
- Margin 0 cm harus benar-benar menghasilkan nol point pada geometri PDF.
- Orientasi lanskap harus menukar lebar/tinggi dan rasio pratinjau.
- Ukuran A4/Letter dan halaman lanjutan harus memakai margin yang sama.

---

### Task 1: Page geometry and validation

**Files:**
- Create: `app/src/main/java/com/aimusic/surat/PageFormat.kt`
- Create: `tools/PageFormatChecks.kt`
- Create: `tools/test-page-format.sh`

**Interfaces:**
- `PageFormatSpec.forSelection(paperSize: String, orientation: String): PageFormatSpec`
- `PageMargins.parse(top: String, right: String, bottom: String, left: String): PageMargins?`
- `PageFormatSpec.withMargins(margins: PageMargins): PageGeometry`
- `PageGeometry.validationError(): String?`

- [x] Write smoke checks for F4 portrait dimensions, A4/Letter dimensions, landscape swap, comma decimal parsing, zero margins, range rejection, and insufficient content area.
- [x] Run checks before implementation and confirm expected unresolved-reference failure.
- [x] Implement pure Kotlin page-format model and validation.
- [x] Run smoke checks and require all assertions to pass.

### Task 2: Integrate format inputs and persistence

**Files:**
- Modify: `app/src/main/java/com/aimusic/surat/MainActivity.kt`

**Interfaces:**
- `FormatPanel` receives `formatError` and displays actionable validation text.
- Margin edit callbacks persist each raw value immediately.

- [x] Add decimal keyboard options and range/error guidance to margin fields.
- [x] Persist each margin edit to SharedPreferences immediately.
- [x] Validate the selected paper/orientation/margins before export and print; show a Toast instead of silently falling back.
- [x] Verify archive/backup retain the same string values and older backup keys remain readable.

### Task 3: Integrate preview geometry

**Files:**
- Modify: `app/src/main/java/com/aimusic/surat/MainActivity.kt`

**Interfaces:**
- `LetterPreview` receives `paperSize`, `orientation`, and four margin strings.

- [x] Pass selected format values into `LetterPreview`.
- [x] Render a fixed-ratio page using the selected dimensions/orientation.
- [x] Scale the four margin insets from cm to preview dp and make page content scrollable inside the paper.
- [x] Verify F4/A4/Letter portrait and landscape aspect ratios and margin insets with the pure geometry smoke checks.

### Task 4: Integrate PDF and print geometry

**Files:**
- Modify: `app/src/main/java/com/aimusic/surat/MainActivity.kt`

- [x] Replace hard-coded dimensions and hidden minimum margin clamps in `createLetterPdf` with `PageGeometry`.
- [x] Reuse one geometry for all body pages and signer continuation pages.
- [x] Place multipage footer inside the configured bottom margin.
- [x] Use the same selected paper/orientation for `PrintAttributes`; keep `NO_MARGINS` because PDF already contains margins.
- [x] Verify source references no longer contain the old `maxOf(2.0f...)` or `maxOf(2.5f...)` clamps.

### Task 5: Versioning and final verification

**Files:**
- Modify: `app/build.gradle.kts`
- Modify: `README.md`
- Modify: `CHANGELOG.md`

- [x] Set versionName `2.8.0` and versionCode `8`.
- [x] Document margin behavior, page sizes, validation, preview, and printer physical-edge caveat.
- [x] Run `tools/test-page-format.sh`.
- [x] Checked build availability; local Gradle build is blocked because no Android SDK/Gradle is installed and the source archive omits the wrapper JAR and Unix gradlew script.
- [x] Verify ZIP integrity and inspect final archive contents.
