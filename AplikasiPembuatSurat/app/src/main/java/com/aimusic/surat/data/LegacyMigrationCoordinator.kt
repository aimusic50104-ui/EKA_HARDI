package com.aimusic.surat.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.security.MessageDigest
import java.time.Instant
import java.util.UUID

internal sealed interface MigrationOutcome {
    data object Active : MigrationOutcome
    data class LegacyFallback(val reason: String) : MigrationOutcome
}

internal object MigrationCoordinator {
    private const val ACTIVATION_PREFS = "surat_migration_state"
    private const val ACTIVATION_KEY = "sqlite_active"
    private const val MIGRATION_NAME = "shared_preferences_v298_to_sqlite_v1"
    private const val ACTIVE_MIGRATION_VERSION = 1
    private val lock = Any()

    fun isActivated(context: Context): Boolean {
        val dbFile = context.getDatabasePath(ManusupDatabase.DATABASE_NAME)
        return dbFile.isFile &&
            context.getSharedPreferences(ACTIVATION_PREFS, Context.MODE_PRIVATE)
                .getBoolean(ACTIVATION_KEY, false)
    }

    fun ensureMigrated(context: Context): MigrationOutcome = synchronized(lock) {
        if (isActivated(context)) {
            return@synchronized validateActive(context)
        }
        val activeFile = context.getDatabasePath(ManusupDatabase.DATABASE_NAME)
        if (activeFile.exists()) {
            val recovery = activateIfComplete(context, activeFile)
            if (recovery != null) return@synchronized recovery
            return@synchronized MigrationOutcome.LegacyFallback(
                "Database SQLite exists but has no completed migration marker; legacy data remains active."
            )
        }

        var runId: String? = null
        var stageName: String? = null
        try {
            val draftPrefs = context.getSharedPreferences("surat_draft", Context.MODE_PRIVATE)
            val archivePrefs = context.getSharedPreferences("surat_archive", Context.MODE_PRIVATE)
            val rawRecordsValue = archivePrefs.all["records"]
            val rawRecords = when (rawRecordsValue) {
                null -> "[]"
                is String -> rawRecordsValue
                else -> throw IllegalStateException(
                    "surat_archive/records has unexpected type ${rawRecordsValue.javaClass.name}; source is preserved."
                )
            }
            val records = JSONArray(rawRecords)
            val fingerprint = sourceFingerprint(context, draftPrefs.all, archivePrefs.all)
            runId = fingerprint.take(32)
            ensureSnapshot(context, runId, draftPrefs.all, archivePrefs.all)
            val journalDirectory = File(context.filesDir, "migration-journal/$runId")
            if (!journalDirectory.exists() && !journalDirectory.mkdirs()) {
                error("Cannot create migration journal directory")
            }
            check(sourceFingerprint(context, draftPrefs.all, archivePrefs.all) == fingerprint) {
                "Legacy preferences or assets changed while the immutable source snapshot was being created."
            }
            writeJournal(journalDirectory, "SOURCE_BACKUP_VERIFIED", "COMPLETED", fingerprint)

            val archiveFiles = snapshotAssetFiles(context)
            val copiedAssetPaths = archiveFiles.map { it.relativeTo(File(context.filesDir, "letter-assets")).invariantSeparatorsPath }.toSet()
            val stageDbName = "manusup-stage-$runId.db"
            stageName = stageDbName
            val helper = ManusupDatabase(context, stageDbName)
            try {
                val db = helper.writableDatabase
                writeJournal(journalDirectory, "DATABASE_CREATED", "COMPLETED", fingerprint)
                recordJournalInDatabase(db, runId, "DATABASE_CREATED", "COMPLETED", JSONObject())
                insertPreferenceSnapshot(db, "surat_draft", draftPrefs.all)
                insertPreferenceSnapshot(db, "surat_archive", archivePrefs.all)
                writeJournal(journalDirectory, "DRAFTS_IMPORTED", "COMPLETED", fingerprint)
                recordJournalInDatabase(db, runId, "PREFERENCES_IMPORTED", "COMPLETED", JSONObject())
                importArchives(db, records, copiedAssetPaths)
                writeJournal(journalDirectory, "ARCHIVES_IMPORTED", "COMPLETED", fingerprint)
                recordJournalInDatabase(db, runId, "ARCHIVES_IMPORTED", "COMPLETED", JSONObject())
                insertAssetMetadata(db, archiveFiles)
                writeJournal(journalDirectory, "ASSETS_RECONCILED", "COMPLETED", fingerprint)
                recordJournalInDatabase(db, runId, "ASSETS_RECONCILED", "COMPLETED", JSONObject())
                insertMigrationMarker(db, fingerprint)
                writeJournal(journalDirectory, "DATABASE_VALIDATED", "STARTED", fingerprint)
                recordJournalInDatabase(db, runId, "DATABASE_VALIDATED", "STARTED", JSONObject())
                val integrity = helper.integrityCheck()
                check(integrity == listOf("ok")) { "SQLite integrity_check failed: $integrity" }
                val foreignKeys = helper.foreignKeyViolations()
                check(foreignKeys.isEmpty()) { "SQLite foreign_key_check failed: $foreignKeys" }
                check(countRows(db, "archive_records") == records.length()) {
                    "Archive row count mismatch: source=${records.length()}, target=${countRows(db, "archive_records")}"
                }
                check(countRows(db, "drafts") == 2) { "Preference snapshots are missing or duplicated" }
                check(countRows(db, "document_assets") == archiveFiles.size) {
                    "Asset row count mismatch: files=${archiveFiles.size}, rows=${countRows(db, "document_assets")}"
                }
                writeJournal(journalDirectory, "DATABASE_VALIDATED", "COMPLETED", fingerprint)
                recordJournalInDatabase(db, runId, "DATABASE_VALIDATED", "COMPLETED", JSONObject())
            } finally {
                helper.close()
            }

            writeJournal(journalDirectory, "ACTIVATING", "STARTED", fingerprint)
            val stagedFile = context.getDatabasePath(stageDbName)
            check(stagedFile.isFile) { "Staging database file is missing" }
            val targetFile = context.getDatabasePath(ManusupDatabase.DATABASE_NAME)
            check(!targetFile.exists()) { "Refusing to replace an existing active database" }
            check(stagedFile.renameTo(targetFile)) { "Atomic staging database activation failed" }
            val checkOutcome = activateIfComplete(context, targetFile)
            check(checkOutcome == MigrationOutcome.Active) {
                "Database activation verification failed: $checkOutcome"
            }
            writeJournal(journalDirectory, "ACTIVATING", "COMPLETED", fingerprint)
            writeJournal(journalDirectory, "MIGRATION", "COMPLETED", fingerprint)
            MigrationOutcome.Active
        } catch (failure: Exception) {
            runId?.let { id ->
                runCatching {
                    writeJournal(
                        File(context.filesDir, "migration-journal/$id"),
                        "MIGRATION",
                        "FAILED",
                        failure.javaClass.simpleName + ": " + (failure.message ?: "unknown error")
                    )
                }
                stageName?.let { name ->
                    runCatching {
                        ManusupDatabase(context, name).use { helper ->
                            val db = helper.writableDatabase
                            recordJournalInDatabase(
                                db,
                                id,
                                "MIGRATION",
                                "FAILED",
                                JSONObject().put("error", failure.message ?: failure.javaClass.simpleName)
                            )
                        }
                    }
                }
            }
            MigrationOutcome.LegacyFallback(
                "SQLite migration did not activate; legacy SharedPreferences and assets were left intact. " +
                    (failure.message ?: failure.javaClass.simpleName)
            )
        }
    }

    private fun validateActive(context: Context): MigrationOutcome {
        return try {
            ManusupDatabase(context).use { helper ->
                check(helper.integrityCheck() == listOf("ok")) { "Active database integrity check failed" }
                check(helper.foreignKeyViolations().isEmpty()) { "Active database has foreign-key violations" }
            }
            MigrationOutcome.Active
        } catch (failure: Exception) {
            MigrationOutcome.LegacyFallback(
                "Active SQLite verification failed; no legacy data was deleted. " +
                    (failure.message ?: failure.javaClass.simpleName)
            )
        }
    }

    private fun activateIfComplete(context: Context, file: File): MigrationOutcome? {
        if (!file.isFile) return null
        return try {
            ManusupDatabase(context).use { helper ->
                val db = helper.readableDatabase
                val completed = db.rawQuery(
                    "SELECT checksum FROM schema_migrations WHERE version = ? AND name = ?",
                    arrayOf(ACTIVE_MIGRATION_VERSION.toString(), MIGRATION_NAME)
                ).use { it.moveToFirst() }
                if (!completed || helper.integrityCheck() != listOf("ok") ||
                    helper.foreignKeyViolations().isNotEmpty()
                ) return null
            }
            val committed = context.getSharedPreferences(ACTIVATION_PREFS, Context.MODE_PRIVATE)
                .edit().putBoolean(ACTIVATION_KEY, true).commit()
            check(committed) { "Activation marker could not be committed" }
            MigrationOutcome.Active
        } catch (failure: Exception) {
            MigrationOutcome.LegacyFallback(
                "Recovered database could not be activated; legacy source remains intact. " +
                    (failure.message ?: failure.javaClass.simpleName)
            )
        }
    }

    private fun insertPreferenceSnapshot(db: SQLiteDatabase, preferenceName: String, values: Map<String, *>) {
        val now = Instant.now().toString()
        val id = UUID.nameUUIDFromBytes("legacy-preferences:$preferenceName".toByteArray(StandardCharsets.UTF_8))
            .toString()
        db.execSQL(
            """
            INSERT OR IGNORE INTO drafts(id, legacy_key, title, payload_json, created_at, updated_at, schema_version)
            VALUES(?, ?, '', ?, ?, ?, 1)
            """.trimIndent(),
            arrayOf(id, preferenceName, TypedPreferenceCodec.encode(values), now, now)
        )
    }

    private fun importArchives(db: SQLiteDatabase, records: JSONArray, copiedAssets: Set<String>) {
        val duplicateNumbers = mutableMapOf<String, Int>()
        for (index in 0 until records.length()) {
            val item = records.optJSONObject(index)
            val rawElement = records.opt(index)
            val rawJson = item?.toString() ?: JSONObject()
                .put("_legacy_raw_value", rawElement)
                .toString()
            val id = deterministicUuid("archive:$index:$rawJson")
            val legacyId = item?.optString("id")?.takeIf { it.isNotEmpty() }
            val title = item?.optString("title").orEmpty()
            val letter = item?.optJSONObject("letter") ?: JSONObject()
            val layout = JSONObject().apply {
                listOf(
                    "signerCount", "signers", "crestUri", "signatureUris", "stampUris",
                    "paperSize", "orientation", "marginTop", "marginRight", "marginBottom",
                    "marginLeft", "signatureMode"
                ).forEach { key ->
                    if (item?.has(key) == true) put(key, item.opt(key))
                }
            }
            val number = letter.optString("number")
            if (number.isNotEmpty()) duplicateNumbers[number] = (duplicateNumbers[number] ?: 0) + 1
            db.execSQL(
                """
                INSERT OR IGNORE INTO archive_records(
                    id, legacy_id, title, letter_payload_json, layout_payload_json,
                    document_status, number_reservation_id, created_at, legacy_raw_json, schema_version
                ) VALUES(?, ?, ?, ?, ?, 'NEEDS_REVIEW', NULL, NULL, ?, 1)
                """.trimIndent(),
                arrayOf(id, legacyId, title, letter.toString(), layout.toString(), rawJson)
            )
            if (number.isNotEmpty()) {
                val numberId = deterministicUuid("legacy-number:$index:$rawJson")
                val details = JSONObject()
                    .put("raw_number", number)
                    .put("duplicate_candidate", false)
                    .put("source_index", index)
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO legacy_number_observations(
                        id, archive_record_id, raw_number, status, reason
                    ) VALUES(?, ?, ?, 'OBSERVED', ?)
                    """.trimIndent(),
                    arrayOf(
                        numberId,
                        id,
                        number,
                        "Exact legacy value retained; code, period, sequence and issuance status are unverified."
                    )
                )
                insertAudit(
                    db, "ARCHIVE", id, "LEGACY_NUMBER_RETAINED",
                    details.put("note", "No numbering rule was inferred.")
                )
            }
            if (item != null) {
                val missing = findMissingAssetReferences(item, copiedAssets)
                missing.forEach { reference ->
                    insertAudit(
                        db, "ARCHIVE", id, "ASSET_REFERENCE_NEEDS_REVIEW",
                        JSONObject().put("reference", reference)
                    )
                }
            }
        }
        duplicateNumbers.filterValues { it > 1 }.forEach { (rawNumber, count) ->
            val rows = db.rawQuery(
                "SELECT id FROM legacy_number_observations WHERE raw_number = ?",
                arrayOf(rawNumber)
            )
            rows.use { cursor ->
                while (cursor.moveToNext()) {
                    db.execSQL(
                        "UPDATE legacy_number_observations SET status = 'NEEDS_REVIEW', reason = ? WHERE id = ?",
                        arrayOf("Duplicate exact legacy number observed $count times; all source archives retained.", cursor.getString(0))
                    )
                }
            }
        }
    }

    private fun insertAssetMetadata(db: SQLiteDatabase, files: List<File>) {
        val assetsRoot = files.firstOrNull()?.let { file ->
            var parent = file.parentFile
            while (parent != null && parent.name != "letter-assets") parent = parent.parentFile
            parent
        }
        files.forEach { file ->
            val root = assetsRoot ?: return@forEach
            val relative = root.toPath().relativize(file.toPath()).toString().replace(File.separatorChar, '/')
            require(relative.split('/').none { it == ".." || it.isBlank() })
            db.execSQL(
                """
                INSERT OR IGNORE INTO document_assets(
                    id, archive_record_id, asset_role, relative_path, original_filename,
                    mime_type, byte_size, sha256
                ) VALUES(?, NULL, 'LEGACY_UNCLASSIFIED', ?, ?, ?, ?, ?)
                """.trimIndent(),
                arrayOf(
                    deterministicUuid("asset:$relative:${file.length()}"),
                    "letter-assets/$relative",
                    file.name,
                    null,
                    file.length(),
                    sha256(file)
                )
            )
        }
    }

    private fun snapshotAssetFiles(context: Context): List<File> {
        val root = File(context.filesDir, "letter-assets")
        if (!root.exists()) return emptyList()
        require(root.isDirectory && !Files.isSymbolicLink(root.toPath())) {
            "Asset root is not a regular directory"
        }
        val result = mutableListOf<File>()
        root.walkTopDown().forEach { file ->
            if (file == root) return@forEach
            require(!Files.isSymbolicLink(file.toPath())) { "Symbolic link in asset directory: ${file.name}" }
            if (file.isDirectory) return@forEach
            require(file.isFile) { "Non-regular asset found: ${file.name}" }
            val relative = root.toPath().relativize(file.toPath()).toString().replace(File.separatorChar, '/')
            require(relative.split('/').none { it == ".." || it.isBlank() })
            result.add(file)
        }
        return result
    }

    private fun ensureSnapshot(
        context: Context,
        runId: String,
        draft: Map<String, *>,
        archive: Map<String, *>
    ): File {
        val root = File(context.filesDir, "migration-backups/$runId")
        val manifest = File(root, "manifest.sha256")
        if (manifest.exists()) {
            verifyManifest(root, manifest)
            return root
        }
        require(!root.exists()) { "Incomplete source snapshot exists; refusing to overwrite it" }
        check(root.mkdirs()) { "Unable to create immutable migration backup" }
        val sharedPrefs = File(context.applicationInfo.dataDir, "shared_prefs")
        listOf("surat_draft.xml", "surat_archive.xml").forEach { name ->
            val source = File(sharedPrefs, name)
            if (source.exists()) {
                require(source.isFile && !Files.isSymbolicLink(source.toPath()))
                copyAndSync(source, File(root, name))
            }
        }
        val assets = snapshotAssetFiles(context)
        val assetRoot = File(context.filesDir, "letter-assets")
        assets.forEach { source ->
            val relative = assetRoot.toPath().relativize(source.toPath()).toString()
            val target = File(File(root, "assets"), relative)
            target.parentFile?.let { parent ->
                if (!parent.isDirectory) check(parent.mkdirs()) { "Unable to create asset snapshot directory" }
            }
            copyAndSync(source, target)
        }
        val metadata = JSONObject()
            .put("source", "SharedPreferences-v2.9.8")
            .put("created_at", Instant.now().toString())
            .put("draft_key_count", draft.size)
            .put("archive_preference_key_count", archive.size)
            .put("archive_records_raw", archive["records"] as? String ?: "[]")
            .put("assets_count", assets.size)
        writeSync(File(root, "source-manifest.json"), metadata.toString(2).toByteArray())
        writeManifest(root, File(root, "manifest.sha256"))
        verifyManifest(root, File(root, "manifest.sha256"))
        return root
    }

    private fun sourceFingerprint(
        context: Context,
        draft: Map<String, *>,
        archive: Map<String, *>
    ): String {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(TypedPreferenceCodec.encode(draft).toByteArray())
        digest.update(TypedPreferenceCodec.encode(archive).toByteArray())
        snapshotAssetFiles(context).sortedBy { it.absolutePath }.forEach { file ->
            digest.update(file.name.toByteArray())
            digest.update(file.length().toString().toByteArray())
            digest.update(sha256Bytes(file))
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun insertMigrationMarker(db: SQLiteDatabase, fingerprint: String) {
        db.beginTransaction()
        try {
            db.execSQL(
                "INSERT OR IGNORE INTO schema_migrations(version, name, applied_at, checksum) VALUES(?, ?, ?, ?)",
                arrayOf(ACTIVE_MIGRATION_VERSION, MIGRATION_NAME, Instant.now().toString(), fingerprint)
            )
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    private fun writeJournal(directory: File, phase: String, status: String, details: String) {
        val file = File(directory, "journal.json")
        val state = if (file.isFile) runCatching { JSONObject(file.readText()) }.getOrElse { JSONObject() }
        else JSONObject()
        val now = Instant.now().toString()
        state.put(
            phase,
            JSONObject()
                .put("status", status)
                .put("updated_at", now)
                .put("details", details)
        )
        state.put("updated_at", now)
        writeSync(file, state.toString(2).toByteArray(StandardCharsets.UTF_8))
    }

    private fun recordJournalInDatabase(
        db: SQLiteDatabase,
        runId: String,
        phase: String,
        status: String,
        details: JSONObject
    ) {
        val now = Instant.now().toString()
        db.execSQL(
            """
            INSERT INTO migration_journal(run_id, phase, status, started_at, updated_at, details_json)
            VALUES(?, ?, ?, ?, ?, ?)
            ON CONFLICT(run_id, phase) DO UPDATE SET
              status = excluded.status, updated_at = excluded.updated_at, details_json = excluded.details_json
            """.trimIndent(),
            arrayOf(runId, phase, status, now, now, details.toString())
        )
    }

    private fun insertAudit(
        db: SQLiteDatabase,
        entityType: String,
        entityId: String,
        event: String,
        details: JSONObject
    ) {
        db.execSQL(
            "INSERT OR IGNORE INTO audit_events(id, entity_type, entity_id, event_type, occurred_at, details_json, source) VALUES(?, ?, ?, ?, ?, ?, 'MIGRATION')",
            arrayOf(
                deterministicUuid("audit:$entityType:$entityId:$event:${details}"),
                entityType,
                entityId,
                event,
                Instant.now().toString(),
                details.toString()
            )
        )
    }

    private fun findMissingAssetReferences(item: JSONObject, copied: Set<String>): Set<String> {
        val strings = mutableListOf<String>()
        fun collect(value: Any?) {
            when (value) {
                is JSONObject -> {
                    val keys = value.keys()
                    while (keys.hasNext()) collect(value.opt(keys.next()))
                }
                is JSONArray -> for (i in 0 until value.length()) collect(value.opt(i))
                is String -> if (
                    value.contains("letter-assets") || value.startsWith("file://") ||
                    value.startsWith("content://")
                ) strings.add(value)
            }
        }
        collect(item)
        val copiedNames = copied.map { it.substringAfterLast('/') }.toSet()
        return strings.filter { reference ->
            val uri = runCatching { Uri.parse(reference) }.getOrNull()
            val name = uri?.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
            name != null && (reference.contains("letter-assets") || reference.startsWith("file://")) &&
                name !in copiedNames
        }.toSet()
    }

    private fun countRows(db: SQLiteDatabase, table: String): Int =
        db.rawQuery("SELECT COUNT(*) FROM $table", null).use {
            check(it.moveToFirst())
            it.getInt(0)
        }

    private fun deterministicUuid(value: String): String =
        UUID.nameUUIDFromBytes(value.toByteArray(StandardCharsets.UTF_8)).toString()

    private fun sha256(file: File): String =
        sha256Bytes(file).joinToString("") { "%02x".format(it) }

    private fun sha256Bytes(file: File): ByteArray {
        val digest = MessageDigest.getInstance("SHA-256")
        FileInputStream(file).use { input ->
            val buffer = ByteArray(32 * 1024)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        }
        return digest.digest()
    }

    private fun copyAndSync(source: File, target: File) {
        FileInputStream(source).use { input ->
            FileOutputStream(target).use { output ->
                input.copyTo(output)
                output.fd.sync()
            }
        }
        check(target.length() == source.length()) { "Snapshot file size mismatch: ${source.name}" }
        check(sha256(target) == sha256(source)) { "Snapshot checksum mismatch: ${source.name}" }
    }

    private fun writeSync(file: File, bytes: ByteArray) {
        file.parentFile?.let { parent ->
            if (!parent.isDirectory) check(parent.mkdirs()) { "Unable to create journal directory" }
        }
        FileOutputStream(file).use { output ->
            output.write(bytes)
            output.fd.sync()
        }
    }

    private fun writeManifest(root: File, output: File) {
        val lines = root.walkTopDown().filter { it.isFile && it != output }
            .map { file ->
                val relative = root.toPath().relativize(file.toPath()).toString()
                    .replace(File.separatorChar, '/')
                "${sha256(file)}  $relative"
            }.sorted().toList()
        writeSync(output, (lines.joinToString("\n") + "\n").toByteArray(StandardCharsets.UTF_8))
    }

    private fun verifyManifest(root: File, manifest: File) {
        val entries = manifest.readLines()
        check(entries.isNotEmpty()) { "Source snapshot manifest is empty" }
        entries.forEach { line ->
            val split = line.split("  ", limit = 2)
            check(split.size == 2) { "Malformed source snapshot manifest" }
            val file = File(root, split[1]).canonicalFile
            check(file.toPath().startsWith(root.canonicalFile.toPath())) { "Manifest path escapes snapshot" }
            check(file.isFile && sha256(file) == split[0]) { "Snapshot verification failed: ${split[1]}" }
        }
    }
}
