package com.aimusic.surat.data

import android.content.Context
import android.content.SharedPreferences
import android.database.sqlite.SQLiteDatabase
import org.json.JSONArray
import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.util.UUID
import java.util.concurrent.CopyOnWriteArraySet

internal object TypedPreferenceCodec {
    fun encode(values: Map<String, *>): String {
        val root = JSONObject()
        values.toSortedMap().forEach { (key, value) ->
            val item = JSONObject()
            when (value) {
                is Boolean -> item.put("type", "boolean").put("value", value)
                is Int -> item.put("type", "int").put("value", value)
                is Long -> item.put("type", "long").put("value", value)
                is Float -> item.put("type", "float").put("value", value.toDouble())
                is String -> item.put("type", "string").put("value", value)
                is Set<*> -> {
                    require(value.all { it is String }) { "Unsupported SharedPreferences set at $key" }
                    val array = JSONArray()
                    value.filterIsInstance<String>().sorted().forEach(array::put)
                    item.put("type", "string_set").put("value", array)
                }
                null -> item.put("type", "null").put("value", JSONObject.NULL)
                else -> throw IllegalArgumentException(
                    "Unsupported SharedPreferences value type at $key: ${value.javaClass.name}"
                )
            }
            root.put(key, item)
        }
        return root.toString()
    }

    fun decode(json: String): Map<String, Any?> {
        val root = JSONObject(json)
        return buildMap {
            val keys = root.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val item = root.getJSONObject(key)
                val value = item.opt("value")
                put(
                    key,
                    when (item.getString("type")) {
                        "boolean" -> item.getBoolean("value")
                        "int" -> item.getInt("value")
                        "long" -> item.getLong("value")
                        "float" -> item.getDouble("value").toFloat()
                        "string" -> item.getString("value")
                        "string_set" -> {
                            val array = item.getJSONArray("value")
                            buildSet {
                                for (index in 0 until array.length()) add(array.getString(index))
                            }
                        }
                        "null" -> null
                        else -> throw IllegalArgumentException(
                            "Unknown stored preference type for $key"
                        )
                    }
                )
            }
        }
    }
}

internal object DraftPreferenceRows {
    private fun rowId(name: String): String =
        UUID.nameUUIDFromBytes("legacy-preferences:$name".toByteArray(StandardCharsets.UTF_8)).toString()

    fun read(context: Context, name: String): Map<String, Any?> {
        ManusupDatabase(context).use { helper ->
            helper.readableDatabase.rawQuery(
                "SELECT payload_json FROM drafts WHERE legacy_key = ?",
                arrayOf(name)
            ).use { cursor ->
                return if (cursor.moveToFirst()) {
                    TypedPreferenceCodec.decode(cursor.getString(0))
                } else {
                    emptyMap()
                }
            }
        }
    }

    fun apply(
        context: Context,
        name: String,
        updates: Map<String, Any?>,
        removals: Set<String>,
        clear: Boolean
    ): Boolean {
        ManusupDatabase(context).use { helper ->
            val db = helper.writableDatabase
            db.beginTransaction()
            try {
                val values = if (clear) mutableMapOf() else readInTransaction(db, name)
                removals.forEach(values::remove)
                updates.forEach { (key, value) -> values[key] = value }
                val now = java.time.Instant.now().toString()
                val encoded = TypedPreferenceCodec.encode(values)
                db.execSQL(
                    """
                    INSERT INTO drafts(id, legacy_key, title, payload_json, created_at, updated_at, schema_version)
                    VALUES(?, ?, '', ?, ?, ?, 1)
                    ON CONFLICT(legacy_key) DO UPDATE SET
                      payload_json = excluded.payload_json,
                      updated_at = excluded.updated_at,
                      schema_version = excluded.schema_version
                    """.trimIndent(),
                    arrayOf(rowId(name), name, encoded, now, now)
                )
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }
        return true
    }

    private fun readInTransaction(db: SQLiteDatabase, name: String): MutableMap<String, Any?> =
        db.rawQuery(
            "SELECT payload_json FROM drafts WHERE legacy_key = ?",
            arrayOf(name)
        ).use { cursor ->
            if (cursor.moveToFirst()) TypedPreferenceCodec.decode(cursor.getString(0)).toMutableMap()
            else mutableMapOf()
        }
}

internal class SqliteSharedPreferences(
    private val context: Context,
    private val name: String
) : SharedPreferences {
    private val listeners = CopyOnWriteArraySet<SharedPreferences.OnSharedPreferenceChangeListener>()

    private fun useSqlite(): Boolean = MigrationCoordinator.isActivated(context)

    private fun values(): Map<String, Any?> =
        if (useSqlite()) DraftPreferenceRows.read(context, name)
        else context.getSharedPreferences(name, Context.MODE_PRIVATE).all

    override fun getAll(): Map<String, *> = values().toMap()
    override fun getString(key: String, defValue: String?): String? =
        values()[key]?.let { it as? String ?: throw ClassCastException("Preference $key is not a String") } ?: defValue
    override fun getStringSet(key: String, defValues: Set<String>?): Set<String>? =
        values()[key]?.let {
            @Suppress("UNCHECKED_CAST")
            (it as? Set<String>)?.toSet() ?: throw ClassCastException("Preference $key is not a String set")
        } ?: defValues?.toSet()
    override fun getInt(key: String, defValue: Int): Int =
        values()[key]?.let { it as? Int ?: throw ClassCastException("Preference $key is not an Int") } ?: defValue
    override fun getLong(key: String, defValue: Long): Long =
        values()[key]?.let { it as? Long ?: throw ClassCastException("Preference $key is not a Long") } ?: defValue
    override fun getFloat(key: String, defValue: Float): Float =
        values()[key]?.let { it as? Float ?: throw ClassCastException("Preference $key is not a Float") } ?: defValue
    override fun getBoolean(key: String, defValue: Boolean): Boolean =
        values()[key]?.let { it as? Boolean ?: throw ClassCastException("Preference $key is not a Boolean") } ?: defValue
    override fun contains(key: String): Boolean = values().containsKey(key)

    override fun edit(): SharedPreferences.Editor =
        if (useSqlite()) SqliteEditor() else LegacyEditor(context.getSharedPreferences(name, Context.MODE_PRIVATE).edit())

    override fun registerOnSharedPreferenceChangeListener(
        listener: SharedPreferences.OnSharedPreferenceChangeListener?
    ) {
        if (listener != null) listeners.add(listener)
    }

    override fun unregisterOnSharedPreferenceChangeListener(
        listener: SharedPreferences.OnSharedPreferenceChangeListener?
    ) {
        if (listener != null) listeners.remove(listener)
    }

    private inner class LegacyEditor(
        private val delegate: SharedPreferences.Editor
    ) : SharedPreferences.Editor by delegate

    private inner class SqliteEditor : SharedPreferences.Editor {
        private val updates = linkedMapOf<String, Any?>()
        private val removals = linkedSetOf<String>()
        private var clear = false

        override fun putString(key: String, value: String?): SharedPreferences.Editor =
            if (value == null) remove(key) else put(key, value)
        override fun putStringSet(key: String, values: Set<String>?): SharedPreferences.Editor =
            if (values == null) remove(key) else put(key, values.toSet())
        override fun putInt(key: String, value: Int): SharedPreferences.Editor = put(key, value)
        override fun putLong(key: String, value: Long): SharedPreferences.Editor = put(key, value)
        override fun putFloat(key: String, value: Float): SharedPreferences.Editor = put(key, value)
        override fun putBoolean(key: String, value: Boolean): SharedPreferences.Editor = put(key, value)
        override fun remove(key: String): SharedPreferences.Editor {
            updates.remove(key)
            removals.add(key)
            return this
        }
        override fun clear(): SharedPreferences.Editor {
            clear = true
            removals.clear()
            updates.clear()
            return this
        }
        override fun commit(): Boolean = persist()
        override fun apply() {
            persist()
        }

        private fun put(key: String, value: Any?): SharedPreferences.Editor {
            removals.remove(key)
            updates[key] = value
            return this
        }

        private fun persist(): Boolean {
            val changed = (updates.keys + removals).toSet()
            val success = DraftPreferenceRows.apply(context, name, updates, removals, clear)
            if (success) listeners.forEach { listener ->
                changed.forEach { key -> listener.onSharedPreferenceChanged(this@SqliteSharedPreferences, key) }
            }
            return success
        }
    }
}

internal fun appPreferences(context: Context, name: String): SharedPreferences =
    SqliteSharedPreferences(context.applicationContext, name)
