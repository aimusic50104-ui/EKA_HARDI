package com.aimusic.surat.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

internal class ManusupDatabase(
    context: Context,
    name: String = DATABASE_NAME
) : SQLiteOpenHelper(context.applicationContext, name, null, DATABASE_VERSION) {

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        SCHEMA.forEach { statement -> db.execSQL(statement) }
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        throw IllegalStateException(
            "Unreviewed database schema migration: $oldVersion -> $newVersion"
        )
    }

    fun integrityCheck(): List<String> =
        readableDatabase.rawQuery("PRAGMA integrity_check", null).use { cursor ->
            buildList {
                while (cursor.moveToNext()) add(cursor.getString(0))
            }
        }

    fun foreignKeyViolations(): List<String> =
        readableDatabase.rawQuery("PRAGMA foreign_key_check", null).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(
                        "${cursor.getString(0)}:${cursor.getString(1)}:" +
                            "${cursor.getString(2)}:${cursor.getInt(3)}"
                    )
                }
            }
        }

    companion object {
        const val DATABASE_NAME = "manusup-v299.db"
        const val DATABASE_VERSION = 1

        private val SCHEMA = listOf(
            """
            CREATE TABLE schema_migrations (
                version INTEGER PRIMARY KEY,
                name TEXT NOT NULL,
                applied_at TEXT NOT NULL,
                checksum TEXT NOT NULL
            )
            """.trimIndent(),
            """
            CREATE TABLE drafts (
                id TEXT PRIMARY KEY,
                legacy_key TEXT UNIQUE,
                title TEXT NOT NULL DEFAULT '',
                payload_json TEXT NOT NULL,
                created_at TEXT,
                updated_at TEXT,
                schema_version INTEGER NOT NULL
            )
            """.trimIndent(),
            """
            CREATE TABLE archive_records (
                id TEXT PRIMARY KEY,
                legacy_id TEXT,
                title TEXT NOT NULL DEFAULT '',
                letter_payload_json TEXT NOT NULL,
                layout_payload_json TEXT NOT NULL,
                document_status TEXT NOT NULL
                    CHECK(document_status IN ('DRAFT','FINAL','CANCELLED','NEEDS_REVIEW')),
                number_reservation_id TEXT,
                created_at TEXT,
                legacy_raw_json TEXT NOT NULL,
                schema_version INTEGER NOT NULL
            )
            """.trimIndent(),
            """
            CREATE TABLE number_reservations (
                id TEXT PRIMARY KEY,
                official_code TEXT NOT NULL,
                numbering_period TEXT NOT NULL,
                sequence_number INTEGER NOT NULL CHECK(sequence_number > 0),
                formatted_number TEXT NOT NULL,
                status TEXT NOT NULL
                    CHECK(status IN ('RESERVED','USED','CANCELLED','NEEDS_REVIEW')),
                archive_record_id TEXT,
                reserved_at TEXT NOT NULL,
                used_at TEXT,
                cancelled_at TEXT,
                legacy_source_id TEXT,
                legacy_raw_number TEXT,
                reconciliation_note TEXT,
                UNIQUE(official_code, numbering_period, sequence_number),
                FOREIGN KEY(archive_record_id)
                    REFERENCES archive_records(id) ON DELETE RESTRICT
            )
            """.trimIndent(),
            """
            CREATE TABLE legacy_number_observations (
                id TEXT PRIMARY KEY,
                archive_record_id TEXT NOT NULL,
                raw_number TEXT NOT NULL,
                status TEXT NOT NULL CHECK(status IN ('OBSERVED','NEEDS_REVIEW')),
                reason TEXT NOT NULL,
                FOREIGN KEY(archive_record_id)
                    REFERENCES archive_records(id) ON DELETE RESTRICT
            )
            """.trimIndent(),
            "CREATE INDEX idx_legacy_numbers_raw ON legacy_number_observations(raw_number)",
            "CREATE INDEX idx_number_reservations_status_period ON number_reservations(status, numbering_period)",
            """
            CREATE TABLE document_types (
                id TEXT PRIMARY KEY,
                type_code TEXT NOT NULL UNIQUE,
                display_name TEXT NOT NULL,
                authority_status TEXT NOT NULL
                    CHECK(authority_status IN ('VERIFIED','PENDING','INACTIVE')),
                source_reference TEXT,
                effective_from TEXT,
                effective_until TEXT
            )
            """.trimIndent(),
            """
            CREATE TABLE archive_classifications (
                id TEXT PRIMARY KEY,
                classification_code TEXT NOT NULL UNIQUE,
                description TEXT NOT NULL,
                legal_source TEXT,
                verification_status TEXT NOT NULL
                    CHECK(verification_status IN ('VERIFIED','PENDING','INACTIVE'))
            )
            """.trimIndent(),
            """
            CREATE TABLE numbering_rules (
                id TEXT PRIMARY KEY,
                document_type_id TEXT,
                official_code TEXT NOT NULL,
                period_definition TEXT NOT NULL,
                format_template TEXT NOT NULL,
                legal_basis TEXT NOT NULL,
                verification_status TEXT NOT NULL
                    CHECK(verification_status IN ('VERIFIED','PENDING','INACTIVE')),
                effective_from TEXT,
                effective_until TEXT,
                FOREIGN KEY(document_type_id)
                    REFERENCES document_types(id) ON DELETE RESTRICT
            )
            """.trimIndent(),
            """
            CREATE TABLE publication_records (
                id TEXT PRIMARY KEY,
                archive_record_id TEXT NOT NULL,
                pdf_relative_path TEXT NOT NULL,
                sha256 TEXT NOT NULL,
                issued_at TEXT NOT NULL,
                format_version INTEGER NOT NULL,
                integrity_status TEXT NOT NULL
                    CHECK(integrity_status IN ('VERIFIED','MISMATCH','MISSING','ERROR')),
                FOREIGN KEY(archive_record_id)
                    REFERENCES archive_records(id) ON DELETE RESTRICT
            )
            """.trimIndent(),
            """
            CREATE TABLE document_assets (
                id TEXT PRIMARY KEY,
                archive_record_id TEXT,
                asset_role TEXT NOT NULL,
                relative_path TEXT NOT NULL,
                original_filename TEXT,
                mime_type TEXT,
                byte_size INTEGER NOT NULL CHECK(byte_size >= 0),
                sha256 TEXT NOT NULL,
                FOREIGN KEY(archive_record_id)
                    REFERENCES archive_records(id) ON DELETE RESTRICT
            )
            """.trimIndent(),
            """
            CREATE TABLE audit_events (
                id TEXT PRIMARY KEY,
                entity_type TEXT NOT NULL,
                entity_id TEXT NOT NULL,
                event_type TEXT NOT NULL,
                occurred_at TEXT NOT NULL,
                details_json TEXT NOT NULL,
                source TEXT NOT NULL
            )
            """.trimIndent(),
            """
            CREATE TABLE migration_journal (
                run_id TEXT NOT NULL,
                phase TEXT NOT NULL,
                status TEXT NOT NULL CHECK(status IN ('STARTED','COMPLETED','FAILED')),
                started_at TEXT NOT NULL,
                updated_at TEXT NOT NULL,
                details_json TEXT NOT NULL,
                PRIMARY KEY(run_id, phase)
            )
            """.trimIndent()
        )
    }
}
