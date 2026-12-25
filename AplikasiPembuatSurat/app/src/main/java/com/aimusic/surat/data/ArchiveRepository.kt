package com.aimusic.surat.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.util.UUID

internal object ArchiveRepository {
    fun read(context: Context, includeCancelled: Boolean = false): List<JSONObject> {
        val records = if (!MigrationCoordinator.isActivated(context)) {
            val raw = context.getSharedPreferences("surat_archive", Context.MODE_PRIVATE)
                .getString("records", "[]") ?: "[]"
            val array = JSONArray(raw)
            List(array.length()) { array.getJSONObject(it) }
        } else {
            ManusupDatabase(context).use { helper ->
                helper.readableDatabase.rawQuery(
                    """
                    SELECT id, legacy_raw_json, title, letter_payload_json
                    FROM archive_records
                    ${if (includeCancelled) "" else "WHERE document_status != 'CANCELLED'"}
                    ORDER BY CASE WHEN created_at IS NULL THEN 1 ELSE 0 END, created_at DESC, rowid ASC
                    """.trimIndent(),
                    null
                ).use { cursor ->
                    buildList {
                        while (cursor.moveToNext()) {
                            val raw = cursor.getString(1)
                            val value = runCatching { JSONObject(raw) }.getOrElse {
                                JSONObject()
                                    .put("title", cursor.getString(2) ?: "Arsip lama perlu ditinjau")
                                    .put("letter", runCatching { JSONObject(cursor.getString(3)) }.getOrElse { JSONObject() })
                                    .put("_legacy_raw_json", raw)
                            }
                            value.put("id", cursor.getString(0))
                            add(value)
                        }
                    }
                }
            }
        }
        return if (includeCancelled) records else records.filterNot(::isCancelled)
    }

    fun save(context: Context, record: JSONObject) {
        if (!MigrationCoordinator.isActivated(context)) {
            val prefs = context.getSharedPreferences("surat_archive", Context.MODE_PRIVATE)
            val current = JSONArray(prefs.getString("records", "[]") ?: "[]")
            val updated = JSONArray().put(record)
            for (index in 0 until current.length()) updated.put(current.get(index))
            check(prefs.edit().putString("records", updated.toString()).commit()) {
                "Legacy archive could not be saved"
            }
            return
        }

        val id = record.optString("id").ifBlank { UUID.randomUUID().toString() }
        record.put("id", id)
        val letter = record.optJSONObject("letter") ?: JSONObject()
        val layout = JSONObject().apply {
            listOf(
                "signerCount", "signers", "crestUri", "signatureUris", "stampUris",
                "paperSize", "orientation", "marginTop", "marginRight", "marginBottom",
                "marginLeft", "signatureMode"
            ).forEach { key -> if (record.has(key)) put(key, record.opt(key)) }
        }
        ManusupDatabase(context).use { helper ->
            val db = helper.writableDatabase
            db.beginTransaction()
            try {
                db.execSQL(
                    """
                    INSERT INTO archive_records(
                        id, legacy_id, title, letter_payload_json, layout_payload_json,
                        document_status, number_reservation_id, created_at, legacy_raw_json, schema_version
                    ) VALUES(?, NULL, ?, ?, ?, 'NEEDS_REVIEW', NULL, ?, ?, 1)
                    """.trimIndent(),
                    arrayOf(
                        id, record.optString("title").ifBlank { "Surat Desa" }, letter.toString(),
                        layout.toString(), Instant.now().toString(), record.toString()
                    )
                )
                val number = letter.optString("number")
                if (number.isNotBlank()) {
                    val observationId = UUID.nameUUIDFromBytes("$id:$number".toByteArray()).toString()
                    db.execSQL(
                        """
                        INSERT INTO legacy_number_observations(id, archive_record_id, raw_number, status, reason)
                        VALUES(?, ?, ?, 'NEEDS_REVIEW', ?)
                        """.trimIndent(),
                        arrayOf(
                            observationId, id, number,
                            "Number retained verbatim; no verified numbering rule is configured."
                        )
                    )
                }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }
    }

    fun softDelete(context: Context, id: String) {
        if (!MigrationCoordinator.isActivated(context)) {
            val prefs = context.getSharedPreferences("surat_archive", Context.MODE_PRIVATE)
            val source = JSONArray(prefs.getString("records", "[]") ?: "[]")
            val retained = JSONArray()
            val timestamp = Instant.now().toString()
            for (index in 0 until source.length()) {
                val record = source.optJSONObject(index)
                if (record == null) {
                    retained.put(source.get(index))
                    continue
                }
                if (record.optString("id") == id) {
                    if (!record.has("_pre_cancel_status")) {
                        record.put("_pre_cancel_status", record.optString("_archive_status", "ACTIVE"))
                    }
                    record.put("_archive_status", "CANCELLED")
                    record.put("_soft_deleted_at", timestamp)
                }
                retained.put(record)
            }
            check(prefs.edit().putString("records", retained.toString()).commit()) {
                "Archive soft-delete could not be saved; original preference remains available."
            }
            return
        }

        ManusupDatabase(context).use { helper ->
            val db = helper.writableDatabase
            db.beginTransaction()
            try {
                val timestamp = Instant.now().toString()
                val previousStatus = db.rawQuery(
                    "SELECT document_status FROM archive_records WHERE id = ?",
                    arrayOf(id)
                ).use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
                if (previousStatus != null && previousStatus != "CANCELLED") {
                    db.execSQL(
                        "UPDATE archive_records SET document_status = 'CANCELLED' WHERE id = ?",
                        arrayOf(id)
                    )
                    db.execSQL(
                        """
                        INSERT INTO audit_events(
                            id, entity_type, entity_id, event_type, occurred_at, details_json, source
                        ) VALUES(?, 'ARCHIVE', ?, 'ARCHIVE_SOFT_DELETED', ?, ?, 'USER')
                        """.trimIndent(),
                        arrayOf(
                            UUID.randomUUID().toString(),
                            id,
                            timestamp,
                            JSONObject().put("previous_status", previousStatus).toString()
                        )
                    )
                }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }
    }

    fun restore(context: Context, id: String): Boolean {
        if (!MigrationCoordinator.isActivated(context)) {
            val prefs = context.getSharedPreferences("surat_archive", Context.MODE_PRIVATE)
            val source = JSONArray(prefs.getString("records", "[]") ?: "[]")
            var found = false
            for (index in 0 until source.length()) {
                val record = source.optJSONObject(index) ?: continue
                if (record.optString("id") == id && isCancelled(record)) {
                    record.remove("_archive_status")
                    record.remove("_soft_deleted_at")
                    record.remove("_pre_cancel_status")
                    found = true
                }
            }
            if (found) {
                check(prefs.edit().putString("records", source.toString()).commit()) {
                    "Archive restore could not be saved."
                }
            }
            return found
        }

        ManusupDatabase(context).use { helper ->
            val db = helper.writableDatabase
            db.beginTransaction()
            try {
                val changed = db.compileStatement(
                    "UPDATE archive_records SET document_status = 'NEEDS_REVIEW' WHERE id = ? AND document_status = 'CANCELLED'"
                ).run {
                    bindString(1, id)
                    executeUpdateDelete()
                }
                if (changed > 0) {
                    db.execSQL(
                        """
                        INSERT INTO audit_events(
                            id, entity_type, entity_id, event_type, occurred_at, details_json, source
                        ) VALUES(?, 'ARCHIVE', ?, 'ARCHIVE_RESTORED', ?, '{}', 'USER')
                        """.trimIndent(),
                        arrayOf(UUID.randomUUID().toString(), id, Instant.now().toString())
                    )
                }
                db.setTransactionSuccessful()
                return changed > 0
            } finally {
                db.endTransaction()
            }
        }
    }

    private fun isCancelled(record: JSONObject): Boolean =
        record.optString("_archive_status") == "CANCELLED"
}
