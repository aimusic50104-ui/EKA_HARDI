package com.aimusic.surat

fun main() {
    val f4 = PageFormatSpec.forSelection("F4", "Potret")
    check(f4.widthPt == 609 && f4.heightPt == 935) { "F4 portrait dimensions" }

    val a4 = PageFormatSpec.forSelection("A4", "Potret")
    check(a4.widthPt == 595 && a4.heightPt == 842) { "A4 dimensions" }

    val letter = PageFormatSpec.forSelection("Letter", "Potret")
    check(letter.widthPt == 612 && letter.heightPt == 792) { "Letter dimensions" }

    val landscape = PageFormatSpec.forSelection("F4", "Lanskap")
    check(landscape.widthPt == 935 && landscape.heightPt == 609) { "F4 landscape swap" }
    check(landscape.aspectRatio > 1f) { "F4 landscape aspect ratio" }
    val a4Landscape = PageFormatSpec.forSelection("A4", "Lanskap")
    check(a4Landscape.widthPt == 842 && a4Landscape.heightPt == 595) { "A4 landscape swap" }
    val letterLandscape = PageFormatSpec.forSelection("Letter", "Lanskap")
    check(letterLandscape.widthPt == 792 && letterLandscape.heightPt == 612) { "Letter landscape swap" }

    val margins = PageMargins.parse("1.0", "0.0", "1,0", "0,0")
        ?: error("Dot and comma decimal values must parse")
    check(margins.topCm == 1f && margins.rightCm == 0f && margins.bottomCm == 1f && margins.leftCm == 0f) {
        "Parsed margin values must be exact"
    }
    val geometry = f4.withMargins(margins)
    check(geometry.leftPt == 0f && geometry.rightMarginPt == 0f) { "Zero margins must remain zero" }
    check(geometry.topPt == 28.3465f && geometry.bottomMarginPt == 28.3465f) { "1 cm conversion" }
    check(geometry.validationError() == null) { "F4 with 1/0 cm margins is valid" }

    listOf("", "abc", "-0.1", "5.1", "NaN", "Infinity", ".", ",").forEach { invalid ->
        check(PageMargins.parse(invalid, "0", "0", "0") == null) { "Invalid margin accepted: '$invalid'" }
    }
    check(PageMargins.parse("5", "5", "5", "5") != null) { "5 cm boundary is valid" }

    val tooSmall = PageGeometry(200, 300, PageMargins(5f, 5f, 5f, 5f))
    check(tooSmall.validationError() != null) { "Insufficient content area must be rejected" }

    println("PASS: page-format assertions completed")
}
