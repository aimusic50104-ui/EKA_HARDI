package com.aimusic.surat

/** Shared paper dimensions and orientation, expressed in PDF points (1/72 inch). */
data class PageFormatSpec(
    val paperSize: String,
    val orientation: String,
    val widthPt: Int,
    val heightPt: Int
) {
    val aspectRatio: Float get() = widthPt.toFloat() / heightPt.toFloat()

    fun withMargins(margins: PageMargins): PageGeometry =
        PageGeometry(widthPt, heightPt, margins)

    companion object {
        fun forSelection(paperSize: String, orientation: String): PageFormatSpec {
            val (portraitWidth, portraitHeight) = when (paperSize) {
                "A4" -> 595 to 842
                "Letter" -> 612 to 792
                else -> 609 to 935 // F4: approximately 21.59 × 33.02 cm
            }
            val landscape = orientation.equals("Lanskap", ignoreCase = true)
            return PageFormatSpec(
                paperSize = when (paperSize) { "A4" -> "A4"; "Letter" -> "Letter"; else -> "F4" },
                orientation = if (landscape) "Lanskap" else "Potret",
                widthPt = if (landscape) portraitHeight else portraitWidth,
                heightPt = if (landscape) portraitWidth else portraitHeight
            )
        }
    }
}

/** Margins are stored in centimeters so the same user values can be shown and persisted. */
data class PageMargins(
    val topCm: Float,
    val rightCm: Float,
    val bottomCm: Float,
    val leftCm: Float
) {
    companion object {
        const val MIN_CM = 0f
        const val MAX_CM = 5f
        const val POINTS_PER_CM = 28.3465f

        fun parse(top: String, right: String, bottom: String, left: String): PageMargins? {
            val values = listOf(top, right, bottom, left).map { raw ->
                raw.trim().replace(',', '.').toFloatOrNull()
            }
            if (values.any { value -> value == null || !value.isFinite() || value < MIN_CM || value > MAX_CM }) {
                return null
            }
            return PageMargins(
                topCm = values[0]!!,
                rightCm = values[1]!!,
                bottomCm = values[2]!!,
                leftCm = values[3]!!
            )
        }
    }
}

data class PageGeometry(
    val widthPt: Int,
    val heightPt: Int,
    val margins: PageMargins
) {
    val topPt: Float get() = margins.topCm * PageMargins.POINTS_PER_CM
    val rightMarginPt: Float get() = margins.rightCm * PageMargins.POINTS_PER_CM
    val bottomMarginPt: Float get() = margins.bottomCm * PageMargins.POINTS_PER_CM
    val leftPt: Float get() = margins.leftCm * PageMargins.POINTS_PER_CM
    val contentRightPt: Float get() = widthPt - rightMarginPt
    val contentBottomPt: Float get() = heightPt - bottomMarginPt
    val contentWidthPt: Float get() = contentRightPt - leftPt
    val contentHeightPt: Float get() = contentBottomPt - topPt
    val aspectRatio: Float get() = widthPt.toFloat() / heightPt.toFloat()

    /** Returns a user-facing error when margins leave too little usable page area. */
    fun validationError(): String? {
        val values = listOf(margins.topCm, margins.rightCm, margins.bottomCm, margins.leftCm)
        if (values.any { !it.isFinite() || it < PageMargins.MIN_CM || it > PageMargins.MAX_CM }) {
            return "Margin harus berada antara 0,0 sampai 5,0 cm."
        }
        if (contentWidthPt <= MIN_CONTENT_WIDTH_PT || contentHeightPt <= MIN_CONTENT_HEIGHT_PT) {
            return "Margin terlalu besar untuk ukuran kertas. Sisakan area isi yang cukup."
        }
        return null
    }

    companion object {
        const val MIN_CONTENT_WIDTH_PT = 120f
        const val MIN_CONTENT_HEIGHT_PT = 250f
    }
}
