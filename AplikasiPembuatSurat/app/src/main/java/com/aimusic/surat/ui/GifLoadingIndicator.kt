package com.aimusic.surat.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.size
import androidx.compose.ui.viewinterop.AndroidView
import pl.droidsonroids.gif.GifImageView
import com.aimusic.surat.R

/**
 * Indikator loading animasi untuk proses memuat/menyimpan/mengekspor surat.
 * Gunakan: GifLoadingIndicator(modifier = Modifier.size(180.dp))
 */
@Composable
fun GifLoadingIndicator(modifier: Modifier = Modifier.size(180.dp)) {
    AndroidView(
        modifier = modifier,
        factory = { context ->
            GifImageView(context).apply {
                setImageResource(R.drawable.loading_surat_desa)
                isFocusable = false
                contentDescription = "Memuat aplikasi Surat Desa Manusup Hilir"
            }
        },
        update = { view ->
            if (view.drawable == null) {
                view.setImageResource(R.drawable.loading_surat_desa)
            }
        }
    )
}
