# Audit and change report — v2.9.6

## Source evidence reviewed
- Two user-provided one-page PDF samples and the supplied screenshots.
- The v2.9.5 source archive, including `MainActivity.kt`, `PageFormat.kt`, signature-grid persistence, and the Android debug workflow.

## Corrections applied
1. Reduced the government crest from 66 pt to 54 pt.
2. Tightened the three-line government heading and contact/address block.
3. Tightened the gap between address/contact text and the double rule.
4. Reduced Gaya 2 title and number sizes and tightened their vertical spacing.
5. Fixed the Nomor/Sifat/Lampiran/Perihal colon and value columns.
6. Added fixed-column rendering for common identity labels inside the body; wrapped value continuations align under the value column.
7. Suppressed empty values for recognized body identity labels.
8. Reduced body line height from 14.5 pt to 13.2 pt and paragraph blank-line gap from 7 pt to 4.5 pt.
9. Reduced signer row spacing from 128 pt to 96 pt and compacted signature/stamp bounds and name offsets.
10. Updated signer vertical reserves so the body paginator reserves space for the compacted signature block.
11. Kept the role line 2 form, 3-column grid, signer continuation pages, SVG vector rendering, Gaya 1/Gaya 2, and existing archive/backup pathways.

## Validation performed in this environment
- 26/26 v2.9.6 static regression assertions passed.
- Workflow YAML parsed successfully.
- ZIP integrity checked after packaging.
- Android `clean assembleDebug` was not run locally because this environment has no Android SDK, Gradle executable, or Kotlin compiler. GitHub Actions is configured to run it and verify APK package/version/checksum.
