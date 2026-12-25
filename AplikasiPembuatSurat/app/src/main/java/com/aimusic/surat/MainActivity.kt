package com.aimusic.surat

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import com.caverock.androidsvg.SVG
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.os.Bundle
import android.net.Uri
import android.print.PrintAttributes
import android.print.PrintManager
import android.widget.Toast
import android.util.Base64
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.aimusic.surat.ui.theme.SuratTheme
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.aimusic.surat.data.MigrationCoordinator
import com.aimusic.surat.data.MigrationOutcome
import com.aimusic.surat.data.appPreferences
import com.aimusic.surat.data.ArchiveRepository
import org.json.JSONArray
import org.json.JSONObject

private data class SignerData(
    val intro: String = "",
    val role: String = "",
    val name: String = "",
    val id: String = "",
    val roleLine2: String = ""
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            var migrationOutcome by remember { mutableStateOf<MigrationOutcome?>(null) }
            LaunchedEffect(Unit) {
                migrationOutcome = withContext(Dispatchers.IO) {
                    MigrationCoordinator.ensureMigrated(this@MainActivity)
                }
            }
            SuratTheme {
                when (val outcome = migrationOutcome) {
                    null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                    MigrationOutcome.Active -> LetterApp()
                    is MigrationOutcome.LegacyFallback -> Column(Modifier.fillMaxSize()) {
                        Text(
                            "SQLite belum diaktifkan. Data lama tetap dipertahankan. ${outcome.reason}",
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(12.dp)
                        )
                        LetterApp()
                    }
                }
            }
        }
    }
}

private fun todayDate(): String = SimpleDateFormat("dd MMMM yyyy", Locale("id", "ID")).format(Date())

private data class LetterData(
    val kabupaten: String = "KAPUAS",
    val kecamatan: String = "MANTANGAI",
    val desa: String = "MANUSUP HILIR",
    val address: String = "",
    val email: String = "",
    val website: String = "",
    val number: String = "",
    val date: String = todayDate(),
    val recipient: String = "",
    val subject: String = "",
    val body: String = "",
    val sakralHeader: Boolean = true,
    val nature: String = "Biasa",
    val attachment: String = "-",
    val style: String = "Gaya 1"
)

@Composable
private fun LetterApp() {
    val context = LocalContext.current
    val prefs = appPreferences(context, "surat_draft")
    var kabupaten by rememberSaveable { mutableStateOf(prefs.getString("kabupaten", "KAPUAS") ?: "KAPUAS") }
    var kecamatan by rememberSaveable { mutableStateOf(prefs.getString("kecamatan", "MANTANGAI") ?: "MANTANGAI") }
    var desa by rememberSaveable { mutableStateOf(prefs.getString("desa", "MANUSUP HILIR") ?: "MANUSUP HILIR") }
    var address by rememberSaveable { mutableStateOf(prefs.getString("address", "") ?: "") }
    var email by rememberSaveable { mutableStateOf(prefs.getString("email", "") ?: "") }
    var website by rememberSaveable { mutableStateOf(prefs.getString("website", "") ?: "") }
    var sakralHeader by rememberSaveable { mutableStateOf(prefs.getBoolean("sakralHeader", true)) }
    var letterStyle by rememberSaveable { mutableStateOf(prefs.getString("letterStyle", "Gaya 1") ?: "Gaya 1") }
    var letterNumber by rememberSaveable { mutableStateOf(prefs.getString("number", "") ?: "") }
    var letterNature by rememberSaveable { mutableStateOf(prefs.getString("nature", "Biasa") ?: "Biasa") }
    var letterAttachment by rememberSaveable { mutableStateOf(prefs.getString("attachment", "-") ?: "-") }
    var letterDate by rememberSaveable { mutableStateOf(prefs.getString("date", todayDate()) ?: todayDate()) }
    var recipient by rememberSaveable { mutableStateOf(prefs.getString("recipient", "") ?: "") }
    var subject by rememberSaveable { mutableStateOf(prefs.getString("subject", "") ?: "") }
    var body by rememberSaveable {
        mutableStateOf(
            prefs.getString(
                "body",
                "Dengan hormat,\n\nSehubungan dengan kegiatan desa, bersama ini kami mengundang Bapak/Ibu untuk hadir pada hari, tanggal, waktu, tempat, dan acara yang akan ditentukan.\n\nDemikian undangan ini disampaikan. Atas perhatian dan kehadirannya, kami ucapkan terima kasih."
            ) ?: ""
        )
    }
    var signerCount by rememberSaveable {
        mutableStateOf(prefs.getString("signerCount", "1")?.toIntOrNull()?.coerceAtLeast(1) ?: 1)
    }
    var selectedSigner by rememberSaveable { mutableStateOf(0) }
    // CETAK_BASAH: PDF menyediakan ruang kosong untuk tanda tangan/cap fisik.
    // SIAP_TTE: PDF tidak menempelkan gambar tanda tangan/cap; TTE harus dilakukan melalui penyelenggara resmi.
    var signatureMode by rememberSaveable { mutableStateOf(prefs.getString("signatureMode", "CETAK_BASAH") ?: "CETAK_BASAH") }
    val signersState = remember {
        mutableStateListOf<SignerData>().apply {
            addAll(readSigners(prefs))
            while (size < signerCount) add(SignerData(role = "Jabatan Penandatangan ${size + 1}"))
        }
    }
    var crestUri by rememberSaveable { mutableStateOf(prefs.getString("crestUri", "") ?: "") }
    val signatureUris = remember {
        mutableStateMapOf<String, String>().apply {
            prefs.all.forEach { (key, value) ->
                if (key.startsWith("signatureUri")) {
                    val signerKey = key.removePrefix("signatureUri")
                    if (signerKey.toIntOrNull() != null) put(signerKey, value as? String ?: "")
                }
            }
            for (i in 0 until signerCount) if (!containsKey(i.toString())) put(i.toString(), prefs.getString("signatureUri$i", "") ?: "")
        }
    }
    val stampUris = remember {
        mutableStateMapOf<String, String>().apply {
            prefs.all.forEach { (key, value) ->
                if (key.startsWith("stampUri")) {
                    val signerKey = key.removePrefix("stampUri")
                    if (signerKey.toIntOrNull() != null) put(signerKey, value as? String ?: "")
                }
            }
            for (i in 0 until signerCount) if (!containsKey(i.toString())) put(i.toString(), prefs.getString("stampUri$i", "") ?: "")
        }
    }
    var paperSize by rememberSaveable { mutableStateOf(prefs.getString("paperSize", "F4") ?: "F4") }
    var orientation by rememberSaveable { mutableStateOf(prefs.getString("orientation", "Potret") ?: "Potret") }
    var marginTop by rememberSaveable { mutableStateOf(prefs.getString("marginTop", "2.5") ?: "2.5") }
    var marginRight by rememberSaveable { mutableStateOf(prefs.getString("marginRight", "3.0") ?: "3.0") }
    var marginBottom by rememberSaveable { mutableStateOf(prefs.getString("marginBottom", "2.5") ?: "2.5") }
    var marginLeft by rememberSaveable { mutableStateOf(prefs.getString("marginLeft", "3.0") ?: "3.0") }
    val selectedPageSpec = PageFormatSpec.forSelection(paperSize, orientation)
    val parsedMargins = PageMargins.parse(marginTop, marginRight, marginBottom, marginLeft)
    val selectedPageGeometry = parsedMargins?.let { selectedPageSpec.withMargins(it) }
    val formatError = when {
        parsedMargins == null -> "Isi semua margin dengan angka 0,0 sampai 5,0 cm. Gunakan titik atau koma untuk desimal."
        else -> selectedPageGeometry?.validationError()
    }
    val previewMargins = parsedMargins ?: PageMargins(0f, 0f, 0f, 0f)
    var showSaveDialog by rememberSaveable { mutableStateOf(false) }
    var saveTitle by rememberSaveable { mutableStateOf("Surat Desa") }
    var showArchiveDialog by rememberSaveable { mutableStateOf(false) }
    var activeTab by rememberSaveable { mutableStateOf("Dokumen") }
    val scroll = rememberScrollState()

    // Semua pemilihan aset visual menggunakan pemilih gambar (Galeri), bukan DocumentsUI.
    // Salin aset terpilih ke penyimpanan privat aplikasi agar URI tetap tersedia untuk arsip/PDF.
    val crestLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let {
            runCatching { importImageAsset(context, it, "crest") }
                .onSuccess { localUri ->
                    crestUri = localUri
                    prefs.edit().putString("crestUri", localUri).apply()
                }
                .onFailure { Toast.makeText(context, "Gagal mengambil lambang: ${it.message}", Toast.LENGTH_LONG).show() }
        }
    }
    val signatureLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let {
            val key = selectedSigner.toString()
            runCatching { importImageAsset(context, it, "signature_$key") }
                .onSuccess { localUri ->
                    signatureUris[key] = localUri
                    prefs.edit().putString("signatureUri$key", localUri).apply()
                }
                .onFailure { Toast.makeText(context, "Gagal mengambil tanda tangan: ${it.message}", Toast.LENGTH_LONG).show() }
        }
    }
    val stampLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let {
            val key = selectedSigner.toString()
            runCatching { importImageAsset(context, it, "stamp_$key") }
                .onSuccess { localUri ->
                    stampUris[key] = localUri
                    prefs.edit().putString("stampUri$key", localUri).apply()
                }
                .onFailure { Toast.makeText(context, "Gagal mengambil stempel: ${it.message}", Toast.LENGTH_LONG).show() }
        }
    }
    val backupExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        uri?.let {
            try {
                fun encodePreferences(source: android.content.SharedPreferences): JSONObject {
                    return JSONObject().apply {
                        source.all.forEach { (key, value) ->
                            val typed = JSONObject()
                            when (value) {
                                is Boolean -> typed.put("type", "boolean").put("value", value)
                                is Int -> typed.put("type", "int").put("value", value)
                                is Long -> typed.put("type", "long").put("value", value)
                                is Float -> typed.put("type", "float").put("value", value.toDouble())
                                is String -> typed.put("type", "string").put("value", value)
                                is Set<*> -> typed.put("type", "string_set").put("value", org.json.JSONArray(value.filterIsInstance<String>()))
                                else -> typed.put("type", "string").put("value", value.toString())
                            }
                            put(key, typed)
                        }
                    }
                }
                val draft = encodePreferences(prefs)
                val archivePrefs = appPreferences(context, "surat_archive")
                val archive = encodePreferences(archivePrefs)
                val assets = org.json.JSONArray()
                val assetDir = File(context.filesDir, "letter-assets")
                assetDir.listFiles()?.filter { file -> file.isFile && file.length() <= 35L * 1024L * 1024L }?.forEach { file ->
                    assets.put(JSONObject().put("name", file.name).put("data", Base64.encodeToString(file.readBytes(), Base64.NO_WRAP)))
                }
                val backup = JSONObject()
                    .put("format", "surat-desa-backup-v3")
                    .put("draft", draft)
                    .put("archive", archive)
                    .put("assets", assets)
                context.contentResolver.openOutputStream(it)?.use { output ->
                    output.write(backup.toString().toByteArray(Charsets.UTF_8))
                } ?: throw IllegalStateException("File tujuan backup tidak dapat dibuka")
                Toast.makeText(context, "Backup berhasil: data, arsip, tipe data, dan aset gambar disertakan.", Toast.LENGTH_LONG).show()
            } catch (error: Exception) {
                Toast.makeText(context, "Backup gagal: ${error.message}", Toast.LENGTH_LONG).show()
            }
        }
    }
    val backupImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let {
            try {
                val raw = context.contentResolver.openInputStream(it)?.bufferedReader(Charsets.UTF_8)?.use { reader -> reader.readText() }
                    ?: throw IllegalStateException("File backup tidak dapat dibaca")
                val backup = JSONObject(raw)
                val format = backup.optString("format")
                require(format == "surat-desa-backup-v2" || format == "surat-desa-backup-v3") { "Format backup tidak dikenali" }
                fun restorePrefs(name: String) {
                    val source = backup.optJSONObject(name) ?: JSONObject()
                    val targetName = if (name == "draft") "surat_draft" else "surat_archive"
                    val target = appPreferences(context, targetName)
                    val editor = target.edit().clear()
                    source.keys().forEach { key ->
                        val item = source.opt(key)
                        if (format == "surat-desa-backup-v3" && item is JSONObject) {
                            when (item.optString("type")) {
                                "boolean" -> editor.putBoolean(key, item.optBoolean("value"))
                                "int" -> editor.putInt(key, item.optInt("value"))
                                "long" -> editor.putLong(key, item.optLong("value"))
                                "float" -> editor.putFloat(key, item.optDouble("value").toFloat())
                                "string_set" -> {
                                    val values = item.optJSONArray("value") ?: org.json.JSONArray()
                                    editor.putStringSet(key, (0 until values.length()).map { index -> values.optString(index) }.toSet())
                                }
                                else -> editor.putString(key, item.optString("value"))
                            }
                        } else {
                            // Kompatibilitas dengan backup v2: nilai lama memang disimpan sebagai teks.
                            editor.putString(key, item?.toString() ?: "")
                        }
                    }
                    editor.commit()
                }
                restorePrefs("draft")
                restorePrefs("archive")
                if (format == "surat-desa-backup-v3") {
                    val assetDir = File(context.filesDir, "letter-assets")
                    if (!assetDir.exists()) assetDir.mkdirs()
                    val assets = backup.optJSONArray("assets") ?: org.json.JSONArray()
                    for (index in 0 until assets.length()) {
                        val item = assets.optJSONObject(index) ?: continue
                        val name = item.optString("name")
                        if (!Regex("[A-Za-z0-9_.-]{1,160}").matches(name)) continue
                        val bytes = Base64.decode(item.optString("data"), Base64.DEFAULT)
                        require(bytes.size <= 35 * 1024 * 1024) { "Aset backup terlalu besar." }
                        File(assetDir, name).writeBytes(bytes)
                    }
                }
                Toast.makeText(context, "Pemulihan selesai. Data, tipe data, arsip, dan aset telah dipulihkan.", Toast.LENGTH_LONG).show()
                (context as? android.app.Activity)?.recreate()
            } catch (error: Exception) {
                Toast.makeText(context, "Pemulihan gagal: ${error.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    Scaffold(
        topBar = {
            // Android 15 / targetSdk 35 dapat menggambar konten di belakang status bar.
            // Insets status bar diterapkan sebelum baris judul agar jam, ikon sinyal,
            // baterai, dan notifikasi tidak menimpa teks aplikasi.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.secondary)
                    .statusBarsPadding()
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.secondary,
                    shadowElevation = 4.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 62.dp)
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                "▤  Surat Desa Manusup Hilir",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp,
                                lineHeight = 20.sp,
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                "EKA PUSPITAWATI - SEKRETARIS DESA MANUSUP HILIR",
                                color = Color.White.copy(alpha = 0.88f),
                                fontWeight = FontWeight.Medium,
                                fontSize = 10.sp,
                                lineHeight = 13.sp,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        },
        bottomBar = {
            Surface(modifier = Modifier.navigationBarsPadding(), shadowElevation = 8.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(onClick = { showSaveDialog = true }) { Text("Simpan") }
                    OutlinedButton(onClick = { showArchiveDialog = true }) { Text("Daftar") }
                    OutlinedButton(onClick = {
                        restoreDraft(context) { saved ->
                            kabupaten = saved.kabupaten
                            kecamatan = saved.kecamatan
                            desa = saved.desa
                            address = saved.address
                            email = saved.email
                            website = saved.website
                            letterNumber = saved.number
                            letterNature = saved.nature
                            letterAttachment = saved.attachment
                            letterDate = saved.date
                            recipient = saved.recipient
                            subject = saved.subject
                            body = saved.body
                            sakralHeader = saved.sakralHeader
                            letterStyle = saved.style
                        }
                        signersState.clear()
                        signersState.addAll(readSigners(prefs))
                        signerCount = prefs.getString("signerCount", "1")?.toIntOrNull()?.coerceAtLeast(1) ?: 1
                        while (signersState.size < signerCount) signersState.add(SignerData(role = "Jabatan Penandatangan ${signersState.size + 1}"))
                    }) { Text("Pulihkan") }
                    OutlinedButton(onClick = { backupExportLauncher.launch("backup_surat_desa.json") }) { Text("Backup") }
                    OutlinedButton(onClick = { backupImportLauncher.launch(arrayOf("application/json", "text/json")) }) { Text("Pulihkan data") }
                    Button(onClick = {
                        if (formatError != null) {
                            Toast.makeText(context, formatError, Toast.LENGTH_LONG).show()
                        } else {
                        val pdf = createLetterPdf(
                            context,
                            LetterData(kabupaten, kecamatan, desa, address, email, website, letterNumber, letterDate, recipient, subject, body, sakralHeader, letterNature, letterAttachment, letterStyle),
                            signerCount,
                            signersState,
                            crestUri,
                            signatureUris,
                            stampUris,
                            paperSize,
                            orientation,
                            marginTop,
                            marginRight,
                            marginBottom,
                            marginLeft,
                            signatureMode = signatureMode
                        )
                        if (pdf != null) sharePdf(context, pdf)
                        }
                    }) { Text("Ekspor PDF") }
                    OutlinedButton(onClick = {
                        if (formatError != null) {
                            Toast.makeText(context, formatError, Toast.LENGTH_LONG).show()
                        } else {
                        val pdf = createLetterPdf(
                            context,
                            LetterData(kabupaten, kecamatan, desa, address, email, website, letterNumber, letterDate, recipient, subject, body, sakralHeader, letterNature, letterAttachment, letterStyle),
                            signerCount,
                            signersState,
                            crestUri,
                            signatureUris,
                            stampUris,
                            paperSize,
                            orientation,
                            marginTop,
                            marginRight,
                            marginBottom,
                            marginLeft,
                            signatureMode = signatureMode
                        )
                        if (pdf != null) printPdf(context, pdf, paperSize, orientation)
                        }
                    }) { Text("Cetak") }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(scroll)
                .background(MaterialTheme.colorScheme.background)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Dokumen", "Template", "Identitas", "Format").forEach { tab ->
                    FilterChip(
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        label = { Text(tab) }
                    )
                }
            }

            if (activeTab == "Template") {
                TemplatePanel(
                    selectedStyle = letterStyle,
                    onStyle = { letterStyle = it; prefs.edit().putString("letterStyle", it).apply() },
                    onTemplate = { type ->
                        when (type) {
                            "Surat Umum" -> {
                                subject = "Pemberitahuan"
                                body = "Dengan hormat,\n\nBersama ini kami sampaikan pemberitahuan kepada Bapak/Ibu mengenai [isi pemberitahuan].\n\nDemikian disampaikan untuk menjadi maklum."
                            }
                            "Undangan" -> {
                                subject = "Undangan"
                                body = "Dengan hormat,\n\nSehubungan dengan kegiatan desa, bersama ini kami mengundang Bapak/Ibu untuk hadir pada hari, tanggal, waktu, tempat, dan acara yang akan ditentukan.\n\nDemikian undangan ini disampaikan. Atas perhatian dan kehadirannya, kami ucapkan terima kasih."
                            }
                            "Surat Keterangan" -> {
                                subject = "Surat Keterangan"
                                body = "Yang bertanda tangan di bawah ini menerangkan bahwa nama yang bersangkutan adalah warga desa dan surat ini dibuat untuk keperluan administrasi."
                            }
                            "Surat Tugas" -> {
                                subject = "Surat Tugas"
                                body = "Dengan ini menugaskan kepada petugas untuk melaksanakan tugas pada tempat dan waktu yang ditentukan."
                            }
                            "Surat Pengantar" -> {
                                subject = "Surat Pengantar"
                                body = "Yang bertanda tangan di bawah ini menerangkan bahwa surat ini dibuat sebagai pengantar ke instansi tujuan."
                            }
                            "Berita Acara" -> {
                                subject = "Berita Acara"
                                body = "Pada hari ini [hari], tanggal [tanggal], bertempat di [tempat], telah dilaksanakan [nama kegiatan].\n\nDemikian berita acara ini dibuat dengan sebenarnya untuk dipergunakan sebagaimana mestinya."
                            }
                            "Surat Pernyataan" -> {
                                subject = "Surat Pernyataan"
                                body = "Yang bertanda tangan di bawah ini:\nNama: [nama]\nTempat/Tanggal Lahir: [tempat, tanggal lahir]\nAlamat: [alamat]\n\nDengan ini menyatakan bahwa [isi pernyataan].\n\nDemikian surat pernyataan ini dibuat dengan sebenarnya dan tanpa paksaan dari pihak mana pun."
                            }
                            else -> {
                                subject = "Surat Kuasa"
                                body = "Yang bertanda tangan di bawah ini sebagai pemberi kuasa memberikan kuasa kepada [nama penerima kuasa] untuk [uraian kewenangan].\n\nDemikian surat kuasa ini dibuat untuk dipergunakan sebagaimana mestinya."
                            }
                        }
                        activeTab = "Dokumen"
                    }
                )
            }

            if (activeTab == "Identitas") {
                IdentityPanel(
                    kabupaten = kabupaten,
                    kecamatan = kecamatan,
                    desa = desa,
                    address = address,
                    email = email,
                    website = website,
                    onKabupaten = { kabupaten = it },
                    onKecamatan = { kecamatan = it },
                    onDesa = { desa = it },
                    onAddress = { address = it },
                    onEmail = { email = it },
                    onWebsite = { website = it }
                )
            }

            if (activeTab == "Format") {
                FormatPanel(
                    signerCount = signerCount,
                    selectedSigner = selectedSigner,
                    signatureMode = signatureMode,
                    onSignatureMode = { signatureMode = it; prefs.edit().putString("signatureMode", it).apply() },
                    signers = signersState,
                    onAddSigner = {
                        if (signerCount >= signersState.size) {
                            signersState.add(SignerData(role = "Jabatan Penandatangan ${signersState.size + 1}"))
                        }
                        signerCount += 1
                        selectedSigner = signerCount - 1
                        saveSigners(prefs, signersState)
                        prefs.edit().putString("signerCount", signerCount.toString()).apply()
                    },
                    onRemoveSigner = {
                        if (signerCount > 1) {
                            val removedIndex = selectedSigner.coerceIn(0, signerCount - 1)
                            signersState.removeAt(removedIndex)
                            signerCount -= 1
                            selectedSigner = selectedSigner.coerceAtMost(signerCount - 1)
                            fun shiftUris(values: SnapshotStateMap<String, String>, prefix: String) {
                                val old = values.toMap()
                                values.clear()
                                old.forEach { (key, value) ->
                                    val oldIndex = key.toIntOrNull() ?: return@forEach
                                    if (oldIndex < removedIndex) values[oldIndex.toString()] = value
                                    else if (oldIndex > removedIndex) values[(oldIndex - 1).toString()] = value
                                }
                                val editor = prefs.edit()
                                old.keys.forEach { editor.remove("$prefix$it") }
                                values.forEach { (key, value) -> editor.putString("$prefix$key", value) }
                                editor.apply()
                            }
                            shiftUris(signatureUris, "signatureUri")
                            shiftUris(stampUris, "stampUri")
                            saveSigners(prefs, signersState)
                            prefs.edit().putString("signerCount", signerCount.toString()).apply()
                        }
                    },
                    onSelectedSigner = { selectedSigner = it },
                    onMoveSigner = { from, to ->
                        if (from in signersState.indices && to in signersState.indices) {
                            val signerValue = signersState[from]
                            signersState[from] = signersState[to]
                            signersState[to] = signerValue
                            fun swapAsset(values: SnapshotStateMap<String, String>, prefix: String) {
                                val a = values[from.toString()].orEmpty()
                                val b = values[to.toString()].orEmpty()
                                if (b.isBlank()) values.remove(from.toString()) else values[from.toString()] = b
                                if (a.isBlank()) values.remove(to.toString()) else values[to.toString()] = a
                                prefs.edit().remove("$prefix$from").remove("$prefix$to")
                                    .putString("$prefix$from", b).putString("$prefix$to", a).apply()
                            }
                            swapAsset(signatureUris, "signatureUri")
                            swapAsset(stampUris, "stampUri")
                            selectedSigner = to
                            saveSigners(prefs, signersState)
                        }
                    },
                    onSignerChange = { index, updated ->
                        if (index in signersState.indices) {
                            signersState[index] = updated
                            saveSigners(prefs, signersState)
                        }
                    },
                    paperSize = paperSize,
                    orientation = orientation,
                    marginTop = marginTop,
                    marginRight = marginRight,
                    marginBottom = marginBottom,
                    marginLeft = marginLeft,
                    formatError = formatError,
                    sakralHeader = sakralHeader,
                    onSakralHeader = { enabled ->
                        sakralHeader = enabled
                        prefs.edit().putBoolean("sakralHeader", enabled).apply()
                    },
                    onPaperSize = {
                        paperSize = it
                        prefs.edit().putString("paperSize", it).apply()
                    },
                    onOrientation = {
                        orientation = it
                        prefs.edit().putString("orientation", it).apply()
                    },
                    onMarginTop = { marginTop = it; prefs.edit().putString("marginTop", it).apply() },
                    onMarginRight = { marginRight = it; prefs.edit().putString("marginRight", it).apply() },
                    onMarginBottom = { marginBottom = it; prefs.edit().putString("marginBottom", it).apply() },
                    onMarginLeft = { marginLeft = it; prefs.edit().putString("marginLeft", it).apply() },
                    onCrest = { crestLauncher.launch("image/*") },
                    onSignature = { signatureLauncher.launch("image/*") },
                    onStamp = { stampLauncher.launch("image/*") },
                    onRemoveCrest = {
                        crestUri = ""
                        prefs.edit().remove("crestUri").apply()
                    },
                    onRemoveSignature = {
                        signatureUris[selectedSigner.toString()] = ""
                        prefs.edit().remove("signatureUri$selectedSigner").apply()
                    },
                    onRemoveStamp = {
                        stampUris[selectedSigner.toString()] = ""
                        prefs.edit().remove("stampUri$selectedSigner").apply()
                    }
                )
            }

            if (activeTab == "Dokumen") {
                DocumentFields(
                    letterNumber = letterNumber,
                    letterDate = letterDate,
                    nature = letterNature,
                    attachment = letterAttachment,
                    recipient = recipient,
                    subject = subject,
                    body = body,
                    onNumber = { letterNumber = it },
                    onGenerateNumber = {
                        Toast.makeText(
                            context,
                            "Penomoran otomatis belum diaktifkan karena aturan resmi belum diverifikasi.",
                            Toast.LENGTH_LONG
                        ).show()
                    },
                    onDate = { letterDate = it },
                    onNature = { letterNature = it; prefs.edit().putString("nature", it).apply() },
                    onAttachment = { letterAttachment = it; prefs.edit().putString("attachment", it).apply() },
                    onRecipient = { recipient = it },
                    onSubject = { subject = it },
                    onBody = { body = it }
                )
            }

            LetterPreview(
                letter = LetterData(kabupaten, kecamatan, desa, address, email, website, letterNumber, letterDate, recipient, subject, body, sakralHeader, letterNature, letterAttachment, letterStyle),
                signerCount = signerCount,
                signers = signersState,
                context = context,
                crestUri = crestUri,
                signatureUris = signatureUris,
                stampUris = stampUris,
                signatureMode = signatureMode,
                paperSize = paperSize,
                orientation = orientation,
                margins = previewMargins
            )
        }
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Simpan surat") },
            text = {
                OutlinedTextField(saveTitle, { saveTitle = it }, Modifier.fillMaxWidth(), label = { Text("Nama surat") })
            },
            confirmButton = {
                TextButton(onClick = {
                    val letter = LetterData(kabupaten, kecamatan, desa, address, email, website, letterNumber, letterDate, recipient, subject, body, sakralHeader, letterNature, letterAttachment, letterStyle)
                    saveDraft(context, letter)
                    saveArchive(context, saveTitle, letter, signerCount, signersState, crestUri, signatureUris, stampUris, paperSize, orientation, marginTop, marginRight, marginBottom, marginLeft, signatureMode)
                    saveSigners(prefs, signersState)
                    prefs.edit()
                        .putString("paperSize", paperSize)
                        .putString("orientation", orientation)
                        .putString("marginTop", marginTop)
                        .putString("marginRight", marginRight)
                        .putString("marginBottom", marginBottom)
                        .putString("marginLeft", marginLeft)
                        .apply()
                    showSaveDialog = false
                }) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) { Text("Batal") }
            }
        )
    }

    if (showArchiveDialog) {
        val records = remember(showArchiveDialog) { readArchive(context) }
        var archiveQuery by remember { mutableStateOf("") }
        val filteredRecords = records.filter { record ->
            listOf(record.title, record.letter.number, record.letter.subject, record.letter.recipient)
                .any { it.contains(archiveQuery, ignoreCase = true) }
        }
        AlertDialog(
            onDismissRequest = { showArchiveDialog = false },
            title = { Text("Daftar Surat") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(archiveQuery, { archiveQuery = it }, Modifier.fillMaxWidth(), label = { Text("Cari judul, nomor, perihal, penerima") })
                    if (records.isEmpty()) {
                        Text("Belum ada surat tersimpan.")
                    } else if (filteredRecords.isEmpty()) {
                        Text("Tidak ada arsip yang cocok.")
                    } else {
                        filteredRecords.forEach { record ->
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(record.title, fontWeight = FontWeight.Bold)
                                    Spacer(Modifier.height(6.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(onClick = {
                                            kabupaten = record.letter.kabupaten
                                            kecamatan = record.letter.kecamatan
                                            desa = record.letter.desa
                                            address = record.letter.address
                                            email = record.letter.email
                                            website = record.letter.website
                                            letterNumber = record.letter.number
                                            letterDate = record.letter.date
                                            recipient = record.letter.recipient
                                            subject = record.letter.subject
                                            body = record.letter.body
                                            sakralHeader = record.letter.sakralHeader
                                            prefs.edit().putBoolean("sakralHeader", sakralHeader).apply()
                                            signerCount = record.signerCount
                                            signersState.clear()
                                            signersState.addAll(record.signers.ifEmpty { readSigners(prefs) })
                                            while (signersState.size < signerCount) signersState.add(SignerData(role = "Jabatan Penandatangan ${signersState.size + 1}"))
                                            saveSigners(prefs, signersState)
                                            prefs.edit().putString("signerCount", signerCount.toString()).apply()
                                            crestUri = record.crestUri
                                            signatureUris.clear(); signatureUris.putAll(record.signatureUris)
                                            stampUris.clear(); stampUris.putAll(record.stampUris)
                                            signatureMode = record.signatureMode
                                            prefs.edit().putString("signatureMode", signatureMode).apply()
                                            paperSize = record.paperSize
                                            orientation = record.orientation
                                            marginTop = record.marginTop
                                            marginRight = record.marginRight
                                            marginBottom = record.marginBottom
                                            marginLeft = record.marginLeft
                                            prefs.edit()
                                                .putString("paperSize", paperSize)
                                                .putString("orientation", orientation)
                                                .putString("marginTop", marginTop)
                                                .putString("marginRight", marginRight)
                                                .putString("marginBottom", marginBottom)
                                                .putString("marginLeft", marginLeft)
                                                .apply()
                                            showArchiveDialog = false
                                        }) { Text("Buka") }
                                        OutlinedButton(onClick = {
                                            deleteArchive(context, record.id)
                                            showArchiveDialog = false
                                        }) { Text("Hapus") }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showArchiveDialog = false }) { Text("Tutup") }
            }
        )
    }
}

@Composable
private fun TemplatePanel(selectedStyle: String, onStyle: (String) -> Unit, onTemplate: (String) -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text("Pilihan Gaya Surat", fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Gaya 1", "Gaya 2").forEach { style ->
                    FilterChip(
                        selected = selectedStyle == style,
                        onClick = { onStyle(style) },
                        label = { Text(if (style == "Gaya 1") "Standar" else "Resmi Berjudul") }
                    )
                }
            }
            Text(
                if (selectedStyle == "Gaya 2") "Gaya 2: judul surat dan nomor dipusatkan di bawah kop; tanggal berada di atas blok tanda tangan."
                else "Gaya 1: tata letak surat dinas standar.",
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(Modifier.height(12.dp))
            Text("Template Cepat", fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Surat Umum", "Undangan", "Surat Keterangan", "Surat Tugas", "Surat Pengantar", "Berita Acara", "Surat Pernyataan", "Surat Kuasa").forEach {
                    OutlinedButton(onClick = { onTemplate(it) }) { Text(it) }
                }
            }
        }
    }
}

@Composable
private fun IdentityPanel(
    kabupaten: String,
    kecamatan: String,
    desa: String,
    address: String,
    email: String,
    website: String,
    onKabupaten: (String) -> Unit,
    onKecamatan: (String) -> Unit,
    onDesa: (String) -> Unit,
    onAddress: (String) -> Unit,
    onEmail: (String) -> Unit,
    onWebsite: (String) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Identitas Pemerintah Desa", fontWeight = FontWeight.Bold)
            OutlinedTextField(kabupaten, onKabupaten, Modifier.fillMaxWidth(), label = { Text("Kabupaten") })
            OutlinedTextField(kecamatan, onKecamatan, Modifier.fillMaxWidth(), label = { Text("Kecamatan") })
            OutlinedTextField(desa, onDesa, Modifier.fillMaxWidth(), label = { Text("Desa") })
            OutlinedTextField(address, onAddress, Modifier.fillMaxWidth(), label = { Text("Alamat kantor") })
            OutlinedTextField(email, onEmail, Modifier.fillMaxWidth(), label = { Text("Email") })
            OutlinedTextField(website, onWebsite, Modifier.fillMaxWidth(), label = { Text("Website") })
        }
    }
}

@Composable
private fun FormatPanel(
    signerCount: Int,
    selectedSigner: Int,
    signatureMode: String,
    onSignatureMode: (String) -> Unit,
    signers: SnapshotStateList<SignerData>,
    onAddSigner: () -> Unit,
    onRemoveSigner: () -> Unit,
    onSelectedSigner: (Int) -> Unit,
    onMoveSigner: (Int, Int) -> Unit,
    onSignerChange: (Int, SignerData) -> Unit,
    paperSize: String,
    orientation: String,
    marginTop: String,
    marginRight: String,
    marginBottom: String,
    marginLeft: String,
    formatError: String?,
    sakralHeader: Boolean,
    onSakralHeader: (Boolean) -> Unit,
    onPaperSize: (String) -> Unit,
    onOrientation: (String) -> Unit,
    onMarginTop: (String) -> Unit,
    onMarginRight: (String) -> Unit,
    onMarginBottom: (String) -> Unit,
    onMarginLeft: (String) -> Unit,
    onCrest: () -> Unit,
    onSignature: () -> Unit,
    onStamp: () -> Unit,
    onRemoveCrest: () -> Unit,
    onRemoveSignature: () -> Unit,
    onRemoveStamp: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val selectedPage = PageFormatSpec.forSelection(paperSize, orientation)
            Text("Format Halaman", fontWeight = FontWeight.Bold)
            Text(
                "${selectedPage.paperSize} · ${selectedPage.orientation} · ${selectedPage.widthPt} × ${selectedPage.heightPt} pt",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("F4", "A4", "Letter").forEach { size ->
                    FilterChip(selected = paperSize == size, onClick = { onPaperSize(size) }, label = { Text(size) })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Potret", "Lanskap").forEach { mode ->
                    FilterChip(selected = orientation == mode, onClick = { onOrientation(mode) }, label = { Text(mode) })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = marginTop, onValueChange = onMarginTop, modifier = Modifier.width(112.dp),
                    label = { Text("Atas cm") }, isError = formatError != null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true
                )
                OutlinedTextField(
                    value = marginRight, onValueChange = onMarginRight, modifier = Modifier.width(112.dp),
                    label = { Text("Kanan cm") }, isError = formatError != null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = marginBottom, onValueChange = onMarginBottom, modifier = Modifier.width(112.dp),
                    label = { Text("Bawah cm") }, isError = formatError != null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true
                )
                OutlinedTextField(
                    value = marginLeft, onValueChange = onMarginLeft, modifier = Modifier.width(112.dp),
                    label = { Text("Kiri cm") }, isError = formatError != null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true
                )
            }
            Text("Margin manual: 0,0–5,0 cm. Angka 0,0 diperbolehkan.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (formatError != null) {
                Text(formatError, fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
            }

            HorizontalDivider()
            Text("Kop dan Tanda Tangan", fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Sakral Kop Pemerintah", fontWeight = FontWeight.Medium)
                    Text(
                        if (sakralHeader) "ON — kop pemerintah ditampilkan pada surat" else "OFF — surat tanpa kop; isi dimulai dari bagian atas",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = sakralHeader, onCheckedChange = onSakralHeader)
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(onClick = onCrest) { Text("Unggah lambang") }
                OutlinedButton(onClick = onRemoveCrest) { Text("Hapus lambang") }
            }

            Text("Mode pengesahan dokumen", fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                FilterChip(selected = signatureMode == "CETAK_BASAH", onClick = { onSignatureMode("CETAK_BASAH") }, label = { Text("Cetak + tanda tangan basah") })
                FilterChip(selected = signatureMode == "SIAP_TTE", onClick = { onSignatureMode("SIAP_TTE") }, label = { Text("Dokumen elektronik / TTE") })
            }
            Text(
                if (signatureMode == "CETAK_BASAH") "PDF cetak tidak menempelkan gambar tanda tangan atau cap. Sediakan area kosong untuk dibubuhi tanda tangan basah dan cap asli setelah dicetak."
                else "Mode ini hanya menyiapkan dokumen elektronik. Aplikasi belum menerbitkan TTE tersertifikasi; lakukan penandatanganan melalui penyelenggara TTE resmi. Cap basah dan gambar tanda tangan tidak dicetak.",
                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(onClick = onAddSigner, modifier = Modifier.weight(1f)) { Text("+ Tambah Pejabat") }
                OutlinedButton(onClick = onRemoveSigner, enabled = signerCount > 1) { Text("Hapus") }
            }
            Text("Jumlah penandatangan: $signerCount", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                repeat(signerCount) { index ->
                    val title = signers.getOrNull(index)?.role.orEmpty().replace("\n", " ")
                    FilterChip(
                        selected = selectedSigner == index,
                        onClick = { onSelectedSigner(index) },
                        label = { Text(if (title.isBlank()) "Pejabat ${index + 1}" else "${index + 1}. $title", maxLines = 1) }
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { onMoveSigner(selectedSigner, selectedSigner - 1) }, enabled = selectedSigner > 0) { Text("Naikkan urutan") }
                OutlinedButton(onClick = { onMoveSigner(selectedSigner, selectedSigner + 1) }, enabled = selectedSigner < signerCount - 1) { Text("Turunkan urutan") }
            }
            Text("Urutan pejabat ditetapkan manual oleh pengguna; aplikasi tidak menebak hierarki jabatan.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

            val safeIndex = selectedSigner.coerceIn(0, signers.lastIndex)
            val signer = signers[safeIndex]
            Text("Formulir Pejabat ${safeIndex + 1}", fontWeight = FontWeight.SemiBold)
            OutlinedTextField(
                signer.intro,
                { onSignerChange(safeIndex, signer.copy(intro = it)) },
                Modifier.fillMaxWidth(),
                label = { Text("Teks di atas jabatan (opsional)") },
                placeholder = { Text("Contoh: Mengetahui / Membuat Pernyataan / Disahkan") },
                supportingText = { Text("Boleh dikosongkan atau diisi teks bebas khusus pejabat ini.") }
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("Mengetahui", "Membuat Pernyataan", "Disahkan").forEach { phrase ->
                    AssistChip(onClick = { onSignerChange(safeIndex, signer.copy(intro = phrase)) }, label = { Text(phrase) })
                }
            }
            OutlinedTextField(
                signer.role,
                { onSignerChange(safeIndex, signer.copy(role = it)) },
                Modifier.fillMaxWidth(),
                label = { Text("Jabatan – baris 1") },
                placeholder = { Text("Contoh: An. PJ. Kepala Desa Manusup Hilir") }
            )
            OutlinedTextField(
                signer.roleLine2,
                { onSignerChange(safeIndex, signer.copy(roleLine2 = it)) },
                Modifier.fillMaxWidth(),
                label = { Text("Jabatan – baris 2 (opsional)") },
                placeholder = { Text("Contoh: Sekretaris Desa") },
                supportingText = { Text("Kosongkan jika tidak memerlukan baris jabatan kedua.") }
            )
            OutlinedTextField(
                signer.name,
                { onSignerChange(safeIndex, signer.copy(name = it)) },
                Modifier.fillMaxWidth(),
                label = { Text("Nama pejabat") }
            )
            OutlinedTextField(
                signer.id,
                { onSignerChange(safeIndex, signer.copy(id = it)) },
                Modifier.fillMaxWidth(),
                label = { Text("NIP / Identitas") }
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(onClick = onSignature) { Text("Simpan referensi tanda tangan") }
                OutlinedButton(onClick = onRemoveSignature) { Text("Hapus tanda tangan") }
                OutlinedButton(onClick = onStamp) { Text("Simpan referensi cap") }
                OutlinedButton(onClick = onRemoveStamp) { Text("Hapus stempel") }
            }
            Text("Gambar referensi tetap tersimpan dalam data/arsip, tetapi tidak ditempelkan pada PDF cetak atau mode persiapan TTE agar tidak menggantikan pengesahan resmi.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun DocumentFields(
    letterNumber: String,
    letterDate: String,
    nature: String,
    attachment: String,
    recipient: String,
    subject: String,
    body: String,
    onNumber: (String) -> Unit,
    onGenerateNumber: () -> Unit,
    onDate: (String) -> Unit,
    onNature: (String) -> Unit,
    onAttachment: (String) -> Unit,
    onRecipient: (String) -> Unit,
    onSubject: (String) -> Unit,
    onBody: (String) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(letterNumber, onNumber, Modifier.fillMaxWidth(), label = { Text("Nomor surat") })
            OutlinedButton(onClick = onGenerateNumber, modifier = Modifier.fillMaxWidth()) { Text("Buat nomor otomatis dari arsip") }
            OutlinedTextField(letterDate, onDate, Modifier.fillMaxWidth(), label = { Text("Tanggal surat (contoh: 25 Desember 2026)") })
            OutlinedTextField(nature, onNature, Modifier.fillMaxWidth(), label = { Text("Sifat surat") })
            OutlinedTextField(attachment, onAttachment, Modifier.fillMaxWidth(), label = { Text("Lampiran") })
            OutlinedTextField(recipient, onRecipient, Modifier.fillMaxWidth(), label = { Text("Kepada") })
            OutlinedTextField(subject, onSubject, Modifier.fillMaxWidth(), label = { Text("Perihal") })
            OutlinedTextField(
                body,
                onBody,
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 160.dp),
                label = { Text("Isi surat") },
                minLines = 6
            )
        }
    }
}

@Composable
private fun LetterPreview(
    letter: LetterData,
    signerCount: Int,
    signers: SnapshotStateList<SignerData>,
    context: Context,
    crestUri: String,
    signatureUris: SnapshotStateMap<String, String>,
    stampUris: SnapshotStateMap<String, String>,
    signatureMode: String,
    paperSize: String,
    orientation: String,
    margins: PageMargins
) {
    // Pratinjau memakai PDF native yang sama dengan tombol Ekspor PDF.
    // Dengan demikian kop, margin, pemenggalan halaman, font, dan tanda tangan
    // berasal dari satu renderer, bukan dua implementasi tata letak berbeda.
    val signerSnapshot = signers.toList()
    val signatureSnapshot = signatureUris.toMap()
    val stampSnapshot = stampUris.toMap()
    // Render PDF pratinjau di worker thread. Compose tidak boleh membuat/menutup
    // PdfDocument ketika recomposition sedang berjalan di main thread.
    val preview by produceState<PdfPreviewResult?>(
        initialValue = null,
        letter, signerCount, signerSnapshot, crestUri, signatureSnapshot,
        stampSnapshot, signatureMode, paperSize, orientation, margins
    ) {
        value = withContext(Dispatchers.IO) {
            val generated = createLetterPdf(
                context, letter, signerCount, signerSnapshot, crestUri, signatureSnapshot, stampSnapshot,
                paperSize, orientation,
                margins.topCm.toString(), margins.rightCm.toString(),
                margins.bottomCm.toString(), margins.leftCm.toString(),
                signatureMode = signatureMode, showToastOnError = false
            )
            generated?.let { file ->
                try { renderPdfFirstPage(context, file) }
                finally { file.delete() }
            }
        }
    }

    // Snapshot delegated state ke local val agar Kotlin dapat melakukan smart cast.
    // Snapshot ini juga memastikan satu render memakai objek preview yang konsisten.
    val previewResult = preview

    Card(
        modifier = Modifier.fillMaxWidth().padding(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White, contentColor = Color.Black),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        if (previewResult == null) {
            Text(
                if (letter.sakralHeader && crestUri.isBlank())
                    "Pratinjau menggunakan lambang SVG bawaan pemerintah."
                else "Pratinjau PDF belum dapat dibuat. Periksa aset SVG dan pengaturan halaman.",
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                color = Color.DarkGray,
                textAlign = TextAlign.Center,
                fontSize = 11.sp
            )
        } else {
            Column {
                Image(
                    bitmap = previewResult.bitmap.asImageBitmap(),
                    contentDescription = "Pratinjau halaman PDF surat",
                    modifier = Modifier.fillMaxWidth()
                )
                if (previewResult.pageCount > 1) {
                    Text(
                        "Pratinjau halaman 1 dari ${previewResult.pageCount}. Halaman lanjutan tersedia pada PDF hasil ekspor.",
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                        color = Color.DarkGray,
                        fontSize = 9.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

private data class PdfPreviewResult(val bitmap: Bitmap, val pageCount: Int)

private fun renderPdfFirstPage(context: Context, file: File): PdfPreviewResult? {
    return try {
        val descriptor = android.os.ParcelFileDescriptor.open(file, android.os.ParcelFileDescriptor.MODE_READ_ONLY)
        descriptor.use { parcel ->
            PdfRenderer(parcel).use { renderer ->
                if (renderer.pageCount < 1) return null
                renderer.openPage(0).use { page ->
                    val scale = minOf(2f, 1600f / page.width.toFloat())
                    val bitmap = Bitmap.createBitmap(
                        (page.width * scale).roundToInt().coerceAtLeast(1),
                        (page.height * scale).roundToInt().coerceAtLeast(1),
                        Bitmap.Config.ARGB_8888
                    )
                    bitmap.eraseColor(android.graphics.Color.WHITE)
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    PdfPreviewResult(bitmap, renderer.pageCount)
                }
            }
        }
    } catch (error: Exception) {
        android.util.Log.e("SuratDesa", "Gagal merender pratinjau PDF", error)
        null
    }
}

/**
 * Impor aset gambar ke penyimpanan privat. SVG asli dipertahankan; raster dibungkus
 * sebagai SVG mandiri dengan data URI agar kompatibel sebagai satu berkas SVG.
 * Catatan: SVG pembungkus raster tetap membawa piksel sumber, bukan vektor path.
 */
private fun importImageAsset(context: Context, source: Uri, key: String): String {
    val mime = context.contentResolver.getType(source)?.lowercase(Locale.ROOT).orEmpty()
    val sourceName = source.lastPathSegment?.substringAfterLast('/')?.substringAfterLast(':').orEmpty()
    val extFromName = sourceName.substringAfterLast('.', "").lowercase(Locale.ROOT)
    val maxBytes = 25L * 1024L * 1024L
    val directory = File(context.filesDir, "letter-assets")
    if (!directory.exists() && !directory.mkdirs()) error("Folder aset tidak dapat dibuat")
    val bytes = context.contentResolver.openInputStream(source).use { input ->
        requireNotNull(input) { "Galeri tidak memberikan akses ke gambar" }
        val output = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(16 * 1024)
        var total = 0L
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            total += count
            require(total <= maxBytes) { "Ukuran gambar melebihi batas 25 MB." }
            output.write(buffer, 0, count)
        }
        output.toByteArray()
    }
    require(bytes.isNotEmpty()) { "Berkas gambar kosong" }

    val isSvg = mime == "image/svg+xml" || extFromName == "svg" ||
        bytes.toString(Charsets.UTF_8).trimStart().startsWith("<svg", ignoreCase = true) ||
        bytes.toString(Charsets.UTF_8).trimStart().startsWith("<?xml", ignoreCase = true) &&
        Regex("<svg\\b", RegexOption.IGNORE_CASE).containsMatchIn(bytes.toString(Charsets.UTF_8))
    val target = File(directory, "$key.svg")
    if (isSvg) {
        require(bytes.size <= 10 * 1024 * 1024) { "SVG terlalu besar (maksimal 10 MB)." }
        val raw = bytes.toString(Charsets.UTF_8)
        require(Regex("<svg\\b", RegexOption.IGNORE_CASE).containsMatchIn(raw)) { "Berkas bukan SVG yang valid." }
        target.writeText(ensureSvgViewBox(raw), Charsets.UTF_8)
    } else {
        val detectedMime = when {
            mime.startsWith("image/") -> mime
            extFromName == "jpg" || extFromName == "jpeg" -> "image/jpeg"
            extFromName == "png" -> "image/png"
            extFromName == "webp" -> "image/webp"
            else -> ""
        }
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            ?: throw IllegalArgumentException("Format gambar tidak dapat dibaca perangkat ini.")
        require(decoded.width > 0 && decoded.height > 0) { "Dimensi gambar tidak valid." }
        decoded.recycle()
        val safeMime = detectedMime.takeIf { it in setOf("image/png", "image/jpeg", "image/webp", "image/gif", "image/bmp", "image/heic", "image/heif", "image/avif") }
            ?: "image/png"
        val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
        val svg = """<svg xmlns="http://www.w3.org/2000/svg" xmlns:xlink="http://www.w3.org/1999/xlink" width="1000" height="1000" viewBox="0 0 1000 1000"><image x="0" y="0" width="1000" height="1000" preserveAspectRatio="xMidYMid meet" href="data:$safeMime;base64,$encoded" xlink:href="data:$safeMime;base64,$encoded"/></svg>"""
        target.writeText(svg, Charsets.UTF_8)
    }
    return Uri.fromFile(target).toString()
}

/** Menambahkan viewBox dari dimensi intrinsik SVG bila sumber lama belum memilikinya. */
private fun ensureSvgViewBox(source: String): String {
    val root = Regex("<svg\\b[^>]*>", RegexOption.IGNORE_CASE).find(source)
        ?: throw IllegalArgumentException("Elemen akar SVG tidak ditemukan")
    val tag = root.value
    if (Regex("\\bviewBox\\s*=", RegexOption.IGNORE_CASE).containsMatchIn(tag)) return source
    fun dimension(name: String): Float? {
        val raw = Regex("\\b$name\\s*=\\s*['\"]([0-9]+(?:\\.[0-9]+)?)", RegexOption.IGNORE_CASE)
            .find(tag)?.groupValues?.getOrNull(1)
        return raw?.toFloatOrNull()?.takeIf { it > 0f }
    }
    val width = dimension("width") ?: throw IllegalArgumentException("Lebar SVG tidak terbaca")
    val height = dimension("height") ?: throw IllegalArgumentException("Tinggi SVG tidak terbaca")
    val updated = tag.dropLast(1) + " viewBox=\"0 0 ${width} ${height}\">"
    return source.replaceRange(root.range, updated)
}

private fun bundledCrestUri(context: Context): String {
    val directory = File(context.filesDir, "letter-assets")
    if (!directory.exists() && !directory.mkdirs()) error("Folder aset logo tidak dapat dibuat")
    val target = File(directory, "logo_daerah_manusup_hilir.svg")
    if (!target.exists() || target.length() == 0L) {
        val raw = context.assets.open("logo_daerah_manusup.svg").bufferedReader(Charsets.UTF_8).use { it.readText() }
        target.writeText(ensureSvgViewBox(raw), Charsets.UTF_8)
    }
    return Uri.fromFile(target).toString()
}

/** Ratakan baris isi surat kiri-kanan; baris terakhir setiap paragraf tetap rata kiri. */
private fun drawJustifiedLine(
    canvas: Canvas,
    line: String,
    paint: Paint,
    left: Float,
    right: Float,
    baseline: Float,
    justify: Boolean
) {
    val words = line.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    if (!justify || words.size < 2) {
        canvas.drawText(line, left, baseline, paint)
        return
    }
    val naturalWidth = words.sumOf { paint.measureText(it).toDouble() }.toFloat()
    val gap = ((right - left) - naturalWidth) / (words.size - 1)
    if (gap <= 1f || gap > paint.textSize * 1.8f) {
        canvas.drawText(line, left, baseline, paint)
        return
    }
    var x = left
    words.forEach { word ->
        canvas.drawText(word, x, baseline, paint)
        x += paint.measureText(word) + gap
    }
}

/**
 * Baca gambar raster asli atau raster yang tertanam di dalam SVG pembungkus.
 * Dipakai untuk pratinjau dan tanda tangan/stempel agar tampilan tetap identik.
 */
private fun decodeAssetBitmap(context: Context, uriString: String): Bitmap? {
    if (uriString.isBlank()) return null
    return try {
        val bytes = context.contentResolver.openInputStream(Uri.parse(uriString))?.use { it.readBytes() } ?: return null
        val direct = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        if (direct != null) return direct
        val xml = bytes.toString(Charsets.UTF_8)
        val data = Regex("""data:(image/[a-zA-Z0-9.+-]+);base64,([A-Za-z0-9+/=\\r\\n]+)""")
            .find(xml)?.groupValues?.get(2) ?: return null
        val embedded = Base64.decode(data, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(embedded, 0, embedded.size)
    } catch (_: Exception) { null }
}

/** Gambar SVG asli sebagai vektor; format raster/SVG-pembungkus digambar sebagai bitmap. */
private fun drawAssetContained(context: Context, uriString: String, canvas: Canvas, bounds: RectF) {
    val raw = runCatching {
        context.contentResolver.openInputStream(Uri.parse(uriString))?.use { it.readBytes() }
            ?.takeIf { it.size <= 10 * 1024 * 1024 }?.toString(Charsets.UTF_8)
    }.getOrNull().orEmpty()
    val isSvgXml = Regex("<svg\\b", RegexOption.IGNORE_CASE).containsMatchIn(raw)
    val isRasterWrapper = Regex("data:image/[^;]+;base64,", RegexOption.IGNORE_CASE).containsMatchIn(raw)
    if (isSvgXml && !isRasterWrapper) {
        try {
            drawSvgContained(context, uriString, canvas, bounds)
            return
        } catch (svgError: Exception) {
            android.util.Log.w("SuratDesa", "SVG tidak dapat dirender langsung; mencoba decoder raster", svgError)
        }
    }
    val bitmap = decodeAssetBitmap(context, uriString)
        ?: throw IllegalArgumentException("Gambar tanda tangan/stempel tidak dapat dibaca.")
    val scale = minOf(bounds.width() / bitmap.width, bounds.height() / bitmap.height)
    require(scale.isFinite() && scale > 0f) { "Ukuran gambar tidak valid." }
    val w = bitmap.width * scale
    val h = bitmap.height * scale
    val dst = RectF(
        bounds.centerX() - w / 2f, bounds.centerY() - h / 2f,
        bounds.centerX() + w / 2f, bounds.centerY() + h / 2f
    )
    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
    canvas.drawBitmap(bitmap, null, dst, paint)
    bitmap.recycle()
}

private fun uriBitmap(context: Context, uriString: String): Bitmap? {
    if (uriString.isBlank()) return null
    return try {
        decodeAssetBitmap(context, uriString) ?: run {
            // SVG vektor murni dirasterkan hanya untuk pratinjau layar.
            val bytes = context.contentResolver.openInputStream(Uri.parse(uriString))?.use { it.readBytes() } ?: return null
            val svg = SVG.getFromString(bytes.toString(Charsets.UTF_8))
            val viewBox = svg.documentViewBox
            val width = (viewBox?.width()?.toInt() ?: 256).coerceIn(1, 1024)
            val height = (viewBox?.height()?.toInt() ?: 256).coerceIn(1, 1024)
            Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also { bitmap ->
                svg.renderToCanvas(Canvas(bitmap), RectF(0f, 0f, width.toFloat(), height.toFloat()))
            }
        }
    } catch (_: Exception) {
        null
    }
}

private data class ArchiveRecord(
    val id: String,
    val title: String,
    val letter: LetterData,
    val signerCount: Int = 1,
    val signers: List<SignerData> = emptyList(),
    val crestUri: String = "",
    val signatureUris: Map<String, String> = emptyMap(),
    val stampUris: Map<String, String> = emptyMap(),
    val paperSize: String = "F4",
    val orientation: String = "Potret",
    val marginTop: String = "2.5",
    val marginRight: String = "3.0",
    val marginBottom: String = "2.5",
    val marginLeft: String = "3.0",
    val signatureMode: String = "CETAK_BASAH"
)

private fun saveArchive(
    context: Context, title: String, letter: LetterData, signerCount: Int,
    signers: List<SignerData>, crestUri: String,
    signatureUris: Map<String, String>, stampUris: Map<String, String>,
    paperSize: String, orientation: String,
    marginTop: String, marginRight: String, marginBottom: String, marginLeft: String, signatureMode: String
) {
    val record = ArchiveRecord(
        id = System.currentTimeMillis().toString(), title = title.ifBlank { "Surat Desa" },
        letter = letter, signerCount = signerCount, signers = signers.toList(), crestUri = crestUri,
        signatureUris = signatureUris.toMap(), stampUris = stampUris.toMap(), paperSize = paperSize,
        orientation = orientation, marginTop = marginTop, marginRight = marginRight,
        marginBottom = marginBottom, marginLeft = marginLeft, signatureMode = signatureMode
    )
    ArchiveRepository.save(context, archiveRecordJson(record))
}

private fun archiveRecordJson(record: ArchiveRecord): JSONObject {
    val signers = JSONArray()
    record.signers.forEach { signers.put(JSONObject().put("intro", it.intro).put("role", it.role).put("roleLine2", it.roleLine2).put("name", it.name).put("id", it.id)) }
    fun mapJson(values: Map<String, String>) = JSONObject().apply { values.forEach { (key, value) -> put(key, value) } }
    return JSONObject()
        .put("id", record.id).put("title", record.title).put("letter", letterJson(record.letter))
        .put("signerCount", record.signerCount).put("signers", signers).put("crestUri", record.crestUri)
        .put("signatureUris", mapJson(record.signatureUris)).put("stampUris", mapJson(record.stampUris))
        .put("paperSize", record.paperSize).put("orientation", record.orientation)
        .put("marginTop", record.marginTop).put("marginRight", record.marginRight)
        .put("marginBottom", record.marginBottom).put("marginLeft", record.marginLeft)
        .put("signatureMode", record.signatureMode)
}

private fun readArchive(context: Context): List<ArchiveRecord> {
    return try {
        ArchiveRepository.read(context).map { item ->
                val signerArray = item.optJSONArray("signers") ?: JSONArray()
                val savedSigners = List(signerArray.length()) { index ->
                    val value = signerArray.optJSONObject(index) ?: JSONObject()
                    SignerData(value.optString("intro"), value.optString("role"), value.optString("name"), value.optString("id"), value.optString("roleLine2"))
                }
                fun readMap(key: String): Map<String, String> {
                    val obj = item.optJSONObject(key) ?: JSONObject()
                    return buildMap { obj.keys().forEach { k -> put(k, obj.optString(k)) } }
                }
                ArchiveRecord(
                    id = item.optString("id"), title = item.optString("title"),
                    letter = letterFromJson(item.optJSONObject("letter") ?: JSONObject()),
                    signerCount = item.optInt("signerCount", savedSigners.size.coerceAtLeast(1)).coerceAtLeast(1),
                    signers = savedSigners, crestUri = item.optString("crestUri"),
                    signatureUris = readMap("signatureUris"), stampUris = readMap("stampUris"),
                    paperSize = item.optString("paperSize", "F4"),
                    orientation = item.optString("orientation", "Potret"),
                    marginTop = item.optString("marginTop", "2.5"),
                    marginRight = item.optString("marginRight", "3.0"),
                    marginBottom = item.optString("marginBottom", "2.5"),
                    marginLeft = item.optString("marginLeft", "3.0"),
                    signatureMode = item.optString("signatureMode", "CETAK_BASAH")
                )
            }
    } catch (_: Exception) { emptyList() }
}

private fun deleteArchive(context: Context, id: String) {
    ArchiveRepository.softDelete(context, id)
}

private fun letterJson(letter: LetterData): JSONObject =
    JSONObject()
        .put("kabupaten", letter.kabupaten)
        .put("kecamatan", letter.kecamatan)
        .put("desa", letter.desa)
        .put("address", letter.address)
        .put("email", letter.email)
        .put("website", letter.website)
        .put("number", letter.number)
        .put("nature", letter.nature)
        .put("attachment", letter.attachment)
        .put("date", letter.date)
        .put("recipient", letter.recipient)
        .put("subject", letter.subject)
        .put("body", letter.body)
        .put("sakralHeader", letter.sakralHeader)
        .put("style", letter.style)

private fun readSigners(prefs: android.content.SharedPreferences): List<SignerData> {
    val defaults = listOf(
        SignerData(role = "Jabatan Penandatangan 1"),
        SignerData(role = "Jabatan Penandatangan 2"),
        SignerData(role = "Jabatan Penandatangan 3")
    )
    val raw = prefs.getString("signers", "")
    if (raw.isNullOrBlank()) return defaults
    return try {
        val array = JSONArray(raw)
        if (array.length() == 0) defaults else List(array.length()) { index ->
            val item = array.optJSONObject(index) ?: JSONObject()
            SignerData(
                item.optString("intro"),
                item.optString("role", "Jabatan Penandatangan ${index + 1}"),
                item.optString("name"),
                item.optString("id"),
                item.optString("roleLine2")
            )
        }
    } catch (_: Exception) {
        defaults
    }
}

private fun letterFromJson(json: JSONObject): LetterData =
    LetterData(
        kabupaten = json.optString("kabupaten", "KAPUAS"),
        kecamatan = json.optString("kecamatan", "MANTANGAI"),
        desa = json.optString("desa", "MANUSUP HILIR"),
        address = json.optString("address", ""),
        email = json.optString("email", ""),
        website = json.optString("website", ""),
        number = json.optString("number", ""),
        nature = json.optString("nature", "Biasa"),
        attachment = json.optString("attachment", "-"),
        date = json.optString("date", todayDate()),
        recipient = json.optString("recipient", ""),
        subject = json.optString("subject", ""),
        body = json.optString("body", ""),
        sakralHeader = json.optBoolean("sakralHeader", true),
        style = json.optString("style", "Gaya 1")
    )

private fun saveSigners(prefs: android.content.SharedPreferences, signers: List<SignerData>) {
    val array = JSONArray()
    signers.forEach { signer ->
        array.put(
            JSONObject()
                .put("intro", signer.intro)
                .put("role", signer.role)
                .put("roleLine2", signer.roleLine2)
                .put("name", signer.name)
                .put("id", signer.id)
        )
    }
    prefs.edit().putString("signers", array.toString()).apply()
}

private fun saveDraft(context: Context, letter: LetterData) {
    val prefs = appPreferences(context, "surat_draft")
    prefs.edit()
        .putString("kabupaten", letter.kabupaten)
        .putString("kecamatan", letter.kecamatan)
        .putString("desa", letter.desa)
        .putString("address", letter.address)
        .putString("email", letter.email)
        .putString("website", letter.website)
        .putString("number", letter.number)
        .putString("nature", letter.nature)
        .putString("attachment", letter.attachment)
        .putString("date", letter.date)
        .putString("recipient", letter.recipient)
        .putString("subject", letter.subject)
        .putString("body", letter.body)
        .putBoolean("sakralHeader", letter.sakralHeader)
        .putString("letterStyle", letter.style)
        .apply()
}

private fun restoreDraft(context: Context, apply: (LetterData) -> Unit) {
    val prefs = appPreferences(context, "surat_draft")
    apply(
        LetterData(
            kabupaten = prefs.getString("kabupaten", "KAPUAS") ?: "KAPUAS",
            kecamatan = prefs.getString("kecamatan", "MANTANGAI") ?: "MANTANGAI",
            desa = prefs.getString("desa", "MANUSUP HILIR") ?: "MANUSUP HILIR",
            address = prefs.getString("address", "") ?: "",
            email = prefs.getString("email", "") ?: "",
            website = prefs.getString("website", "") ?: "",
            number = prefs.getString("number", "") ?: "",
            nature = prefs.getString("nature", "Biasa") ?: "Biasa",
            attachment = prefs.getString("attachment", "-") ?: "-",
            date = prefs.getString("date", todayDate()) ?: todayDate(),
            recipient = prefs.getString("recipient", "") ?: "",
            subject = prefs.getString("subject", "Undangan") ?: "",
            body = prefs.getString("body", "") ?: "",
            sakralHeader = prefs.getBoolean("sakralHeader", true),
            style = prefs.getString("letterStyle", "Gaya 1") ?: "Gaya 1"
        )
    )
}

private fun createLetterPdf(
    context: Context,
    letter: LetterData,
    signerCount: Int,
    signers: List<SignerData>,
    crestUri: String,
    signatureUris: Map<String, String>,
    stampUris: Map<String, String>,
    paperSize: String,
    orientation: String,
    marginTop: String,
    marginRight: String,
    marginBottom: String,
    marginLeft: String,
    signatureMode: String = "CETAK_BASAH",
    showToastOnError: Boolean = true
): File? {
    val document = PdfDocument()
    var activePage: PdfDocument.Page? = null
    var outputFile: File? = null
    return try {
        // Jika belum ada logo pilihan, gunakan master SVG bawaan. Logo raster juga
        // diterima dan digambar proporsional; SVG path murni tetap dirender sebagai vektor.
        val effectiveCrestUri = if (letter.sakralHeader && crestUri.isBlank()) {
            bundledCrestUri(context)
        } else crestUri
        // Logo pemerintah menggunakan SVG vektor. Tanda tangan dan stempel menerima
        // raster maupun SVG; raster digambar langsung ke Canvas PDF dengan sampling baik.
        val dir = File(context.cacheDir, "pdf")
        if (!dir.exists() && !dir.mkdirs()) throw IllegalStateException("Folder PDF tidak dapat dibuat")
        val file = File(dir, "surat_${System.currentTimeMillis()}.pdf")
        outputFile = file
        val margins = PageMargins.parse(marginTop, marginRight, marginBottom, marginLeft)
            ?: throw IllegalArgumentException("Margin harus berupa angka 0,0 sampai 5,0 cm.")
        val geometry = PageFormatSpec.forSelection(paperSize, orientation).withMargins(margins)
        geometry.validationError()?.let { throw IllegalArgumentException(it) }
        val width = geometry.widthPt
        val height = geometry.heightPt

        // Hanya blok pejabat yang memiliki minimal satu isian atau aset yang ditampilkan.
        // Indeks aset dipetakan ulang agar pejabat yang kosong tidak meninggalkan kolom kosong.
        val activeSignerIndices = (0 until signerCount.coerceAtMost(signers.size)).filter { index ->
            val signer = signers[index]
            signer.intro.isNotBlank() || signer.role.isNotBlank() || signer.roleLine2.isNotBlank() ||
                signer.name.isNotBlank() || signer.id.isNotBlank() || !signatureUris[index.toString()].isNullOrBlank() ||
                !stampUris[index.toString()].isNullOrBlank()
        }
        val pdfSigners = mutableStateListOf<SignerData>().apply {
            activeSignerIndices.forEach { add(signers[it]) }
        }
        val pdfSignatureUris = mutableStateMapOf<String, String>().apply {
            activeSignerIndices.forEachIndexed { newIndex, oldIndex ->
                signatureUris[oldIndex.toString()]?.let { put(newIndex.toString(), it) }
            }
        }
        val pdfStampUris = mutableStateMapOf<String, String>().apply {
            activeSignerIndices.forEachIndexed { newIndex, oldIndex ->
                stampUris[oldIndex.toString()]?.let { put(newIndex.toString(), it) }
            }
        }
        val pdfSignerCount = pdfSigners.size
        val top = geometry.topPt
        val right = geometry.contentRightPt
        val bottom = geometry.contentBottomPt
        val left = geometry.leftPt

        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.BLACK
            textSize = 11.5f
            typeface = android.graphics.Typeface.create("serif", android.graphics.Typeface.NORMAL)
        }
        val resolvedBody = resolveTemplatePlaceholders(letter.body, letter)
        val bodyLines = wrapLetterBody(resolvedBody, bodyPaint, right - left)
        // Tipografi surat dinas dibuat lebih rapat namun tetap terbaca. Baris kosong
        // memakai tinggi lebih kecil agar surat pendek tidak terdorong ke halaman kedua.
        val lineHeight = 13.2f
        // Area tanda tangan dihitung sesuai jumlah baris penandatangan yang benar-benar aktif.
        // Maksimal enam blok pada halaman tanda tangan utama: 3 kolom x 2 baris.
        // Penandatangan berikutnya otomatis masuk halaman lanjutan.
        val signerReserve = when {
            pdfSignerCount <= 0 -> 8f
            pdfSignerCount <= 3 -> 110f
            else -> 205f
        }
        // Sinkron dengan posisi akhir metadata yang digambar oleh drawLetterHeaderAndMetadata.
        val firstBodyY = measureFirstBodyY(letter, top)
        val firstCapacity = (((bottom - signerReserve - firstBodyY) / lineHeight).toInt()).coerceAtLeast(1)
        val nextCapacity = (((bottom - top - 45f - signerReserve) / lineHeight).toInt()).coerceAtLeast(1)
        val chunks = mutableListOf<List<String>>()
        var offset = 0
        if (bodyLines.isEmpty()) chunks.add(emptyList())
        else {
            val first = bodyLines.take(firstCapacity)
            chunks.add(first)
            offset = first.size
            while (offset < bodyLines.size) {
                val part = bodyLines.drop(offset).take(nextCapacity)
                chunks.add(part)
                offset += part.size
            }
        }

        val extraSignerPages = if (pdfSignerCount > 6) (pdfSignerCount - 6 + 5) / 6 else 0
        val totalPdfPages = chunks.size + extraSignerPages
        chunks.forEachIndexed { pageIndex, lines ->
            val pageInfo = PdfDocument.PageInfo.Builder(width, height, pageIndex + 1).create()
            val page = document.startPage(pageInfo)
            activePage = page
            val canvas = page.canvas
            canvas.drawColor(android.graphics.Color.WHITE)
            val bodyStart = if (pageIndex == 0) {
                drawLetterHeaderAndMetadata(canvas, letter, effectiveCrestUri, context, width.toFloat(), left, right, top)
            } else {
                val continuation = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = android.graphics.Color.DKGRAY
                    textSize = 9f
                    textAlign = Paint.Align.RIGHT
                }
                val continuationTitle = listOf(letter.desa.trim(), letter.number.trim())
                    .filter { it.isNotBlank() }.joinToString(" • ")
                if (continuationTitle.isNotBlank()) {
                    canvas.drawText(continuationTitle, right, top + 12f, continuation)
                }
                top + 45f
            }
            var y = bodyStart
            lines.forEachIndexed { lineIndex, line ->
                if (line.isNotEmpty()) {
                    if (line.startsWith(BODY_LABEL_MARKER)) {
                        val parts = line.removePrefix(BODY_LABEL_MARKER).split('\t', limit = 2)
                        val label = parts.getOrNull(0).orEmpty()
                        val value = parts.getOrNull(1).orEmpty()
                        if (label.isNotBlank()) {
                            canvas.drawText(label, left, y, bodyPaint)
                            canvas.drawText(":", left + BODY_LABEL_COLON_OFFSET, y, bodyPaint)
                        }
                        canvas.drawText(value, left + BODY_LABEL_VALUE_OFFSET, y, bodyPaint)
                    } else {
                        val continuesParagraph = lines.getOrNull(lineIndex + 1)?.isNotEmpty() == true
                        drawJustifiedLine(canvas, line, bodyPaint, left, right, y, continuesParagraph)
                    }
                    y += lineHeight
                } else {
                    y += 4.5f
                }
            }
            if (pageIndex == chunks.lastIndex && pdfSignerCount > 0) {
                var signY = minOf(y + 12f, bottom - if (pdfSignerCount <= 2) 165f else 275f)
                if (letter.style == "Gaya 2" && letter.date.isNotBlank()) {
                    val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = android.graphics.Color.BLACK
                        textSize = 9f
                        textAlign = Paint.Align.RIGHT
                        typeface = android.graphics.Typeface.create("serif", android.graphics.Typeface.NORMAL)
                    }
                    val dateText = "${letter.desa.trim()}, ${letter.date.trim()}"
                    canvas.drawText(dateText, right, signY, datePaint)
                    signY += 15f
                }
                drawSigners(
                    canvas, signY, left, right, pdfSignerCount.coerceAtMost(6), pdfSigners,
                    pdfSignatureUris, pdfStampUris, context, bottom, startIndex = 0, signatureMode = signatureMode
                )
            }
            if (totalPdfPages > 1) {
                val footer = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = android.graphics.Color.DKGRAY
                    textSize = 8f
                    textAlign = Paint.Align.CENTER
                }
                canvas.drawText("Halaman ${pageIndex + 1} dari $totalPdfPages", width / 2f, bottom - 4f, footer)
            }
            document.finishPage(page)
            activePage = null
        }
        // Penandatangan ke-7 dan seterusnya dilanjutkan pada halaman khusus,
        // maksimal enam blok tanda tangan per halaman (3 kolom x 2 baris).
        repeat(extraSignerPages) { extraPageIndex ->
            val startIndex = 6 + extraPageIndex * 6
            val pageCount = minOf(6, pdfSignerCount - startIndex)
            val pageInfo = PdfDocument.PageInfo.Builder(width, height, chunks.size + extraPageIndex + 1).create()
            val page = document.startPage(pageInfo)
            activePage = page
            val canvas = page.canvas
            canvas.drawColor(android.graphics.Color.WHITE)
            val heading = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.BLACK
                textSize = 12f
                typeface = android.graphics.Typeface.create("serif", android.graphics.Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("LANJUTAN TANDA TANGAN", width / 2f, top + 35f, heading)
            drawSigners(canvas, top + 90f, left, right, pageCount, pdfSigners, pdfSignatureUris, pdfStampUris, context, bottom, startIndex, signatureMode)
            val footer = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.DKGRAY
                textSize = 8f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("Halaman ${chunks.size + extraPageIndex + 1} dari $totalPdfPages", width / 2f, bottom - 4f, footer)
            document.finishPage(page)
            activePage = null
        }
        FileOutputStream(file).use { document.writeTo(it) }
        file
    } catch (error: Exception) {
        outputFile?.delete()
        android.util.Log.e("SuratDesa", "Gagal membuat PDF", error)
        if (showToastOnError) Toast.makeText(context, error.message ?: "Gagal membuat PDF", Toast.LENGTH_LONG).show()
        null
    } finally {
        // Jangan pernah close() ketika PdfDocument masih mempunyai halaman aktif.
        // Ini menutup jalur crash IllegalStateException: Current page not finished!
        activePage?.let { page -> runCatching { document.finishPage(page) } }
        runCatching { document.close() }
    }
}

private const val BODY_LABEL_MARKER = "@@SD_LABEL@@"
private const val BODY_LABEL_COLON_OFFSET = 116f
private const val BODY_LABEL_VALUE_OFFSET = 126f

private fun wrapLetterBody(body: String, paint: Paint, maxWidth: Float): List<String> {
    val result = mutableListOf<String>()
    val labelPattern = Regex(
        "^(Nama|Jabatan|Kecamatan|Kabupaten|NIK|Tempat/Tanggal Lahir|Tempat/Tgl Lahir|Jenis Kelamin|Agama|Pekerjaan|Alamat)\\s*:\\s*(.*)$",
        RegexOption.IGNORE_CASE
    )
    body.replace("\r\n", "\n").replace('\r', '\n').split('\n').forEach { rawParagraph ->
        val paragraph = rawParagraph.trim()
        if (paragraph.isBlank()) {
            result.add("")
        } else {
            val labelMatch = labelPattern.matchEntire(paragraph)
            if (labelMatch != null) {
                val label = labelMatch.groupValues[1].trim()
                val value = labelMatch.groupValues[2].trim()
                // Kolom isian kosong tidak menghasilkan label/titik dua yatim di PDF.
                if (value.isNotBlank()) {
                    val valueWidth = (maxWidth - BODY_LABEL_VALUE_OFFSET).coerceAtLeast(60f)
                    var current = StringBuilder()
                    val valueLines = mutableListOf<String>()
                    value.split(Regex("\\s+")).forEach { word ->
                        val candidate = if (current.isEmpty()) word else "$current $word"
                        if (paint.measureText(candidate) <= valueWidth) {
                            current = StringBuilder(candidate)
                        } else {
                            if (current.isNotEmpty()) valueLines.add(current.toString())
                            if (paint.measureText(word) <= valueWidth) current = StringBuilder(word)
                            else {
                                var part = StringBuilder()
                                word.forEach { char ->
                                    val next = part.toString() + char
                                    if (paint.measureText(next) > valueWidth && part.isNotEmpty()) {
                                        valueLines.add(part.toString())
                                        part = StringBuilder(char.toString())
                                    } else part.append(char)
                                }
                                current = part
                            }
                        }
                    }
                    if (current.isNotEmpty()) valueLines.add(current.toString())
                    valueLines.forEachIndexed { index, line ->
                        val currentLabel = if (index == 0) label else ""
                        result.add("$BODY_LABEL_MARKER$currentLabel\t$line")
                    }
                }
            } else {
                var current = StringBuilder()
                paragraph.split(Regex("\\s+")).forEach { word ->
                    val candidate = if (current.isEmpty()) word else "${current} $word"
                    if (paint.measureText(candidate) <= maxWidth) {
                        current = StringBuilder(candidate)
                    } else {
                        if (current.isNotEmpty()) result.add(current.toString())
                        if (paint.measureText(word) <= maxWidth) current = StringBuilder(word)
                        else {
                            var part = StringBuilder()
                            word.forEach { char ->
                                val next = part.toString() + char
                                if (paint.measureText(next) > maxWidth && part.isNotEmpty()) {
                                    result.add(part.toString())
                                    part = StringBuilder(char.toString())
                                } else part.append(char)
                            }
                            current = part
                        }
                    }
                }
                if (current.isNotEmpty()) result.add(current.toString())
            }
        }
    }
    while (result.lastOrNull()?.isNullOrEmpty() == true) result.removeAt(result.lastIndex)
    return result
}

/** Isi template yang memakai placeholder identitas akan diselaraskan dengan data desa aktif. */
private fun resolveTemplatePlaceholders(value: String, letter: LetterData): String {
    val replacements = mapOf(
        "\\[\\s*Nama Desa\\s*]" to letter.desa,
        "\\[\\s*Nama Kecamatan\\s*]" to letter.kecamatan,
        "\\[\\s*Nama Kabupaten\\s*]" to letter.kabupaten
    )
    return replacements.entries.fold(value) { text, (pattern, replacement) ->
        text.replace(Regex(pattern, RegexOption.IGNORE_CASE), replacement.ifBlank { "-" })
    }
}

private fun visibleLetterMetadata(letter: LetterData): List<Pair<String, String>> =
    listOf(
        "Nomor" to if (letter.style == "Gaya 2") "" else letter.number,
        "Sifat" to letter.nature,
        "Lampiran" to letter.attachment,
        "Perihal" to if (letter.style == "Gaya 2") "" else letter.subject
    ).filter { (_, value) -> value.isNotBlank() }

private fun measureFirstBodyY(letter: LetterData, top: Float): Float {
    var metadataTop = top + 20f
    if (letter.sakralHeader) {
        val headerTop = top + 5f
        var contentBottom = headerTop + 57f
        var contactY = headerTop + 64f
        if (letter.address.isNotBlank()) {
            contentBottom = contactY
            contactY += 9.5f
        }
        val contact = listOf(letter.email.trim(), letter.website.trim()).filter { it.isNotBlank() }
        if (contact.isNotEmpty()) contentBottom = contactY
        val ruleY = maxOf(headerTop + 61f, contentBottom + 2.5f)
        metadataTop = ruleY + 10f
    }
    if (letter.style == "Gaya 2") {
        // Garis kop + judul dan nomor surat terpusat seperti contoh surat keterangan.
        return metadataTop + if (letter.number.isNotBlank()) 41f else 31f
    }
    val hasDate = letter.date.isNotBlank()
    val rows = visibleLetterMetadata(letter)
    val rowStart = metadataTop + if (hasDate) 15f else 4.5f
    val rowsBottom = if (rows.isEmpty()) rowStart - 12f else rowStart + rows.size * 12.5f
    val recipientBottom = if (letter.recipient.isNotBlank()) rowStart + 38f else rowStart - 12f
    val hasMetadata = hasDate || rows.isNotEmpty() || letter.recipient.isNotBlank()
    return if (hasMetadata) maxOf(rowsBottom, recipientBottom) + 9f else metadataTop + 6f
}

private fun drawLetterHeaderAndMetadata(
    canvas: Canvas?,
    letter: LetterData,
    crestUri: String,
    context: Context,
    pageWidth: Float,
    left: Float,
    right: Float,
    top: Float
): Float {
    val target = canvas ?: return top + 220f
    val center = (left + right) / 2f
    val availableWidth = right - left
    val heading = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.BLACK
        textAlign = Paint.Align.CENTER
        typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
    }
    val sub = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.BLACK
        textAlign = Paint.Align.CENTER
        textSize = 9.5f
        typeface = android.graphics.Typeface.create("serif", android.graphics.Typeface.NORMAL)
    }

    var metadataTop = top + 20f
    if (letter.sakralHeader) {
    // Kop proporsional: lambang di kiri, identitas instansi berada di tengah bidang teks.
    val headerTop = top + 5f
    val logoSize = 54f
    val logoLeft = left + 3f
    val textLeft = left + logoSize + 9f
    val textRight = right - 3f
    // Seluruh baris kop dipusatkan terhadap lebar halaman, bukan hanya kolom di kanan logo.
    val textCenter = center
    if (crestUri.isNotBlank()) {
        val logoBounds = RectF(logoLeft, headerTop, logoLeft + logoSize, headerTop + logoSize)
        try {
            drawAssetContained(context, crestUri, target, logoBounds)
        } catch (customLogoError: Exception) {
            android.util.Log.w("SuratDesa", "Logo pilihan gagal dirender; memakai SVG bawaan", customLogoError)
            val fallback = bundledCrestUri(context)
            if (fallback != crestUri) drawAssetContained(context, fallback, target, logoBounds)
            else throw customLogoError
        }
    }

    val headings = buildList {
        if (letter.kabupaten.isNotBlank()) add("PEMERINTAH KABUPATEN ${letter.kabupaten.trim()}")
        if (letter.kecamatan.isNotBlank()) add("KECAMATAN ${letter.kecamatan.trim()}")
        if (letter.desa.isNotBlank()) add("PEMERINTAH DESA ${letter.desa.trim()}")
    }
    var headingY = headerTop + 21f
    headings.forEachIndexed { index, line ->
        heading.textSize = when (index) { 0 -> 14.2f; 1 -> 13.4f; else -> 13.4f }
        // Skala sedikit mengecil jika nama wilayah panjang agar tidak menabrak lambang/margin.
        val maxTextWidth = minOf(
            textRight - textLeft,
            2f * minOf(textCenter - (logoLeft + logoSize + 10f), right - textCenter)
        ).coerceAtLeast(80f)
        while (heading.measureText(line.uppercase(Locale("id", "ID"))) > maxTextWidth && heading.textSize > 10f) {
            heading.textSize -= 0.5f
        }
        target.drawText(line.uppercase(Locale("id", "ID")), textCenter, headingY, heading)
        headingY += 17f
    }

    // Baris alamat/kontak bersifat opsional. Jika kosong, garis naik mengikuti elemen terakhir.
    var contentBottom = headerTop + 57f
    var contactY = headerTop + 64f
    if (letter.address.isNotBlank()) {
        target.drawText(letter.address, center, contactY, sub)
        contentBottom = contactY
        contactY += 9.5f
    }
    val contact = listOf(letter.email.trim(), letter.website.trim())
        .filter { it.isNotBlank() }.joinToString(" | ")
    if (contact.isNotBlank()) {
        target.drawText(contact, center, contactY, sub)
        contentBottom = contactY
    }

    val ruleY = maxOf(headerTop + 61f, contentBottom + 2.5f)
    val thickRule = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.BLACK
        strokeWidth = 2.6f
    }
    val thinRule = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.BLACK
        strokeWidth = 0.8f
    }
    target.drawLine(left, ruleY, right, ruleY, thickRule)
    target.drawLine(left, ruleY + 4f, right, ruleY + 4f, thinRule)

        metadataTop = ruleY + 10f
    }

    if (letter.style == "Gaya 2") {
        val title = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.BLACK
            textAlign = Paint.Align.CENTER
            textSize = 13.2f
            typeface = android.graphics.Typeface.create("serif", android.graphics.Typeface.BOLD)
        }
        val numberPaint = Paint(title).apply {
            textSize = 9.5f
            typeface = android.graphics.Typeface.create("serif", android.graphics.Typeface.NORMAL)
        }
        val titleText = letter.subject.trim().ifBlank { "SURAT KETERANGAN" }.uppercase(Locale("id", "ID") )
        var titleSize = title.textSize
        while (title.measureText(titleText) > availableWidth && titleSize > 9f) {
            titleSize -= 0.5f
            title.textSize = titleSize
        }
        val titleY = metadataTop + 12f
        target.drawText(titleText, center, titleY, title)
        if (letter.number.isNotBlank()) target.drawText("Nomor : ${letter.number.trim()}", center, titleY + 13f, numberPaint)
        return titleY + if (letter.number.isNotBlank()) 29f else 19f
    }

    val normal = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.BLACK
        textSize = 10.5f
        typeface = android.graphics.Typeface.create("serif", android.graphics.Typeface.NORMAL)
    }
    val boldLabel = Paint(normal).apply {
        typeface = android.graphics.Typeface.create("serif", android.graphics.Typeface.BOLD)
    }
    val datePaint = Paint(normal).apply {
        textSize = 9f
        textAlign = Paint.Align.RIGHT
    }
    var y = metadataTop
    val dateText = if (letter.date.isNotBlank()) {
        listOf(letter.desa.trim(), letter.date.trim()).filter { it.isNotBlank() }.joinToString(", ")
    } else ""
    if (dateText.isNotBlank()) target.drawText(dateText, right, y, datePaint)

    val rows = visibleLetterMetadata(letter)
    val rowStart = y + if (dateText.isNotBlank()) 15f else 4.5f
    // Kolom label dan titik dua tetap, sehingga seluruh titik dua dan nilai sejajar.
    val colonX = left + 100f
    val valueX = left + 110f
    rows.forEachIndexed { index, pair ->
        val rowY = rowStart + index * 12.5f
        target.drawText(pair.first, left, rowY, normal)
        target.drawText(":", colonX, rowY, boldLabel)
        val valuePaint = Paint(normal)
        val maxValueWidth = right - valueX
        var value = pair.second.trim()
        while (valuePaint.measureText(value) > maxValueWidth && valuePaint.textSize > 8.5f) {
            valuePaint.textSize -= 0.5f
        }
        target.drawText(value, valueX, rowY, valuePaint)
    }

    // Blok tujuan hanya dicetak jika kolom Kepada benar-benar diisi.
    if (letter.recipient.isNotBlank()) {
        val recipientX = left + availableWidth * 0.60f
        val recipientPaint = Paint(normal)
        val recipientMax = right - recipientX
        val recipient = letter.recipient.trim()
        while (recipientPaint.measureText(recipient) > recipientMax && recipientPaint.textSize > 8.5f) {
            recipientPaint.textSize -= 0.5f
        }
        target.drawText("Kepada Yth.", recipientX, rowStart, normal)
        target.drawText(recipient, recipientX, rowStart + 15f, recipientPaint)
        target.drawText("di Tempat", recipientX, rowStart + 30f, normal)
    }

    val rowsBottom = if (rows.isEmpty()) rowStart - 12f else rowStart + rows.size * 12.5f
    val recipientBottom = if (letter.recipient.isNotBlank()) rowStart + 38f else rowStart - 12f
    val hasMetadata = dateText.isNotBlank() || rows.isNotEmpty() || letter.recipient.isNotBlank()
    return if (hasMetadata) maxOf(rowsBottom, recipientBottom) + 9f else metadataTop + 6f
}

/** Strictly detects standalone SVG XML; raster wrappers and embedded raster images are rejected. */
private fun isGenuineSvg(context: Context, uriString: String): Boolean {
    return try {
        val uri = Uri.parse(uriString)
        context.contentResolver.openInputStream(uri).use { stream ->
            requireNotNull(stream) { "Aset SVG tidak dapat dibaca" }
            val output = java.io.ByteArrayOutputStream()
            val buffer = ByteArray(16 * 1024)
            var total = 0
            while (true) {
                val count = stream.read(buffer)
                if (count < 0) break
                total += count
                if (total > 10 * 1024 * 1024) return false
                output.write(buffer, 0, count)
            }
            val content = output.toByteArray().toString(Charsets.UTF_8)
            val hasSvgRoot = Regex("<svg\\b", RegexOption.IGNORE_CASE).containsMatchIn(content)
            val embedsRaster = Regex(
                "<(image|feimage|foreignObject|script|filter|text|textPath|tspan)\\b|data:image/|(?:xlink:)?href\\s*=\\s*['\"](?!#)|url\\(\\s*['\"]?(?!#)",
                RegexOption.IGNORE_CASE
            ).containsMatchIn(content)
            return hasSvgRoot && !embedsRaster
        }
    } catch (_: Exception) { false }
}

/** Render SVG paths/shapes directly onto the PDF Canvas; no Bitmap is created or embedded. */
private fun drawSvgContained(context: Context, uriString: String, canvas: Canvas, bounds: RectF) {
    val uri = Uri.parse(uriString)
    val raw = context.contentResolver.openInputStream(uri).use { stream ->
        requireNotNull(stream) { "Aset SVG tidak dapat dibaca" }
        val reader = stream.bufferedReader(Charsets.UTF_8)
        val content = reader.readText()
        require(content.toByteArray(Charsets.UTF_8).size <= 10 * 1024 * 1024) { "SVG melebihi batas 10 MB" }
        content
    }
    val normalized = ensureSvgViewBox(raw)
    val svg = ByteArrayInputStream(normalized.toByteArray(Charsets.UTF_8)).use { SVG.getFromInputStream(it) }
    val viewBox = svg.documentViewBox
        ?: throw IllegalArgumentException("ViewBox SVG tidak tersedia")
    require(viewBox.width() > 0f && viewBox.height() > 0f) { "Dimensi SVG tidak valid" }
    // Viewport eksplisit mempertahankan proporsi dan memastikan path SVG digambar
    // langsung ke Canvas PDF (tanpa Bitmap), terpusat di dalam area logo.
    val scale = minOf(bounds.width() / viewBox.width(), bounds.height() / viewBox.height())
    require(scale.isFinite() && scale > 0f) { "Skala SVG tidak valid" }
    val drawnWidth = viewBox.width() * scale
    val drawnHeight = viewBox.height() * scale
    val offsetX = bounds.left + (bounds.width() - drawnWidth) / 2f
    val offsetY = bounds.top + (bounds.height() - drawnHeight) / 2f
    canvas.save()
    try {
        canvas.clipRect(bounds)
        canvas.translate(offsetX, offsetY)
        canvas.scale(scale, scale)
        canvas.translate(-viewBox.left, -viewBox.top)
        svg.renderToCanvas(canvas)
    } finally {
        canvas.restore()
    }
}

private fun drawSigners(
    canvas: Canvas,
    y: Float,
    left: Float,
    right: Float,
    signerCount: Int,
    signers: List<SignerData>,
    signatureUris: Map<String, String>,
    stampUris: Map<String, String>,
    context: Context,
    bottom: Float,
    startIndex: Int = 0,
    signatureMode: String = "CETAK_BASAH"
) {
    val count = signerCount.coerceAtLeast(0)
    if (count == 0) return
    val usableWidth = right - left
    val single = count == 1
    // Satu pejabat ditempatkan di kanan bawah. Dua/ tiga pejabat mengikuti urutan
    // yang disusun pada panel; lebih dari tiga memakai dua kolom agar tetap terbaca.
    val columns = when { count == 1 -> 1; else -> 2 }
    val cellWidth = usableWidth / columns
    val rowHeight = if (count <= 3) 154f else 166f
    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.BLACK
        textAlign = Paint.Align.CENTER
        textSize = 9f
        typeface = android.graphics.Typeface.create("serif", android.graphics.Typeface.NORMAL)
    }
    val bold = Paint(textPaint).apply {
        textSize = 10f
        typeface = android.graphics.Typeface.create("serif", android.graphics.Typeface.BOLD)
    }
    val introPaint = Paint(textPaint).apply { typeface = android.graphics.Typeface.create("serif", android.graphics.Typeface.BOLD) }
    val guidePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.GRAY
        style = Paint.Style.STROKE
        strokeWidth = 0.8f
        pathEffect = android.graphics.DashPathEffect(floatArrayOf(3f, 2f), 0f)
    }
    fun drawCenteredLines(value: String, paint: Paint, centerX: Float, startY: Float, maxWidth: Float, maxLines: Int): Float {
        val lines = mutableListOf<String>()
        var current = ""
        value.replace('\n', ' ').split(Regex("\\s+")).filter { it.isNotBlank() }.forEach { word ->
            val candidate = if (current.isBlank()) word else "$current $word"
            if (paint.measureText(candidate) <= maxWidth || current.isBlank()) current = candidate
            else { lines.add(current); current = word }
        }
        if (current.isNotBlank()) lines.add(current)
        lines.take(maxLines).forEachIndexed { lineIndex, line -> canvas.drawText(line, centerX, startY + lineIndex * 11f, paint) }
        return startY + minOf(lines.size, maxLines) * 11f
    }
    repeat(count) { localIndex ->
        val index = startIndex + localIndex
        val row = localIndex / columns
        val col = if (single) 0 else localIndex % columns
        val cellLeft = left + cellWidth * col
        val cellRight = cellLeft + cellWidth
        // Untuk satu penandatangan, blok ditambatkan ke sisi kanan halaman.
        val signatureCenter = when {
            single -> right - 54f
            localIndex == 0 -> minOf(cellLeft + 155f, cellRight - 42f)
            col == 1 -> cellRight - 54f
            else -> cellLeft + cellWidth / 2f
        }
        val signer = signers.getOrNull(index) ?: SignerData()
        val rowTop = y + row * rowHeight
        var textY = rowTop
        val textWidth = if (single) 190f else cellWidth - 12f
        if (signer.intro.isNotBlank()) textY = drawCenteredLines(signer.intro, introPaint, signatureCenter, textY, textWidth, 2)
        if (signer.role.isNotBlank()) textY = drawCenteredLines(signer.role, textPaint, signatureCenter, textY, textWidth, 2)
        if (signer.roleLine2.isNotBlank()) textY = drawCenteredLines(signer.roleLine2, textPaint, signatureCenter, textY, textWidth, 2)
        val signatureTop = maxOf(rowTop + 31f, textY + 4f)
        val signatureRect = RectF(signatureCenter - 47f, signatureTop + 26f, signatureCenter + 47f, signatureTop + 67f)
        val isPrimary = localIndex == 0 && startIndex == 0
        if (signatureMode == "CETAK_BASAH") {
            // Area cap 4 cm (≈113,4 pt) sebagai panduan cetak; cap asli dibubuhkan
            // setelah dicetak. Ukuran ini acuan desain umum, bukan klaim ukuran cap desa.
            if (isPrimary) {
                val stampSize = 113.4f
                val stampRect = RectF(
                    signatureRect.left - stampSize + 12f,
                    signatureTop - 5f,
                    signatureRect.left + 12f,
                    signatureTop - 5f + stampSize
                )
                canvas.drawOval(stampRect, guidePaint)
                val guideText = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.GRAY; textSize = 6.5f; textAlign = Paint.Align.CENTER }
                canvas.drawText("AREA CAP", stampRect.centerX(), stampRect.centerY(), guideText)
            }
            // Ruang tanda tangan basah sengaja dibiarkan kosong. Gambar tanda tangan
            // atau cap yang diunggah tidak dicetak sebagai pengganti pengesahan fisik.
            canvas.drawLine(signatureRect.left, signatureRect.bottom + 1f, signatureRect.right, signatureRect.bottom + 1f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.LTGRAY; strokeWidth = 0.6f })
        } else {
            // Mode elektronik tidak memalsukan TTE. Sertifikat/QR resmi harus
            // ditambahkan oleh layanan TTE terverifikasi di luar aplikasi ini.
            val note = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.DKGRAY; textSize = 7f; textAlign = Paint.Align.CENTER }
            canvas.drawText("RUANG TTE RESMI", signatureCenter, signatureTop + 48f, note)
        }
        val nameY = signatureTop + 82f
        if (signer.name.isNotBlank()) canvas.drawText(signer.name, signatureCenter, nameY, bold)
        if (signer.id.isNotBlank()) canvas.drawText("NIP. ${signer.id}", signatureCenter, nameY + 10f, textPaint)
    }
    if (signatureMode == "SIAP_TTE") {
        val note = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.DKGRAY; textSize = 7f; textAlign = Paint.Align.CENTER }
        canvas.drawText("BELUM DITANDATANGANI ELEKTRONIK — PROSES MELALUI PENYELENGGARA TTE RESMI", (left + right) / 2f, minOf(bottom - 14f, y + rowHeight * ((count + columns - 1) / columns) - 4f), note)
    }
}

private fun sharePdf(context: Context, file: File) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Ekspor surat PDF"))
}

private fun printPdf(context: Context, file: File, paperSize: String, orientation: String) {
    val printManager = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
    val pageSpec = PageFormatSpec.forSelection(paperSize, orientation)
    val mediaSize = PrintAttributes.MediaSize(
        "SURAT_${pageSpec.paperSize}_${pageSpec.orientation}",
        "${pageSpec.paperSize} ${pageSpec.orientation}",
        (pageSpec.widthPt * 1000f / 72f).roundToInt(),
        (pageSpec.heightPt * 1000f / 72f).roundToInt()
    )
    val attrs = PrintAttributes.Builder()
        .setMediaSize(mediaSize)
        .setResolution(PrintAttributes.Resolution("pdf", "pdf", 300, 300))
        .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
        .build()

    printManager.print(
        "Surat Desa",
        object : android.print.PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: android.os.CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val pageCount = countPdfPages(file)
                val info = android.print.PrintDocumentInfo.Builder("surat.pdf")
                    .setContentType(android.print.PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(pageCount)
                    .build()
                callback.onLayoutFinished(info, oldAttributes != newAttributes)
            }

            override fun onWrite(
                pages: Array<out android.print.PageRange>,
                destination: android.os.ParcelFileDescriptor,
                cancellationSignal: android.os.CancellationSignal?,
                callback: WriteResultCallback
            ) {
                try {
                    FileOutputStream(destination.fileDescriptor).use { output ->
                        file.inputStream().use { input -> input.copyTo(output) }
                    }
                    val pageCount = countPdfPages(file)
                    callback.onWriteFinished(pages)
                } catch (error: Exception) {
                    callback.onWriteFailed(error.message)
                }
            }
        },
        attrs
    )
}


private fun countPdfPages(file: File): Int {
    return try {
        android.os.ParcelFileDescriptor.open(file, android.os.ParcelFileDescriptor.MODE_READ_ONLY).use { descriptor ->
            PdfRenderer(descriptor).use { renderer -> renderer.pageCount.coerceAtLeast(1) }
        }
    } catch (_: Exception) {
        1
    }
}
