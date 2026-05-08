package com.ade.fuzzyrisk.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext

class SalesRepository(context: Context) {
    private val helper = SalesDbHelper(context.applicationContext)
    private val _records = MutableStateFlow<List<SalesRecord>>(emptyList())
    val records: StateFlow<List<SalesRecord>> = _records

    suspend fun refresh() = withContext(Dispatchers.IO) {
        _records.value = helper.readAll()
    }

    suspend fun insert(record: SalesRecord): Long = withContext(Dispatchers.IO) {
        val id = helper.insert(record)
        _records.value = helper.readAll()
        id
    }
}

private class SalesDbHelper(context: Context) : SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_NAME (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                dateMillis INTEGER NOT NULL,
                phoneType TEXT NOT NULL,
                sales INTEGER NOT NULL,
                stock INTEGER NOT NULL,
                demand INTEGER NOT NULL,
                riskLevel TEXT NOT NULL,
                zValue REAL NOT NULL,
                fuzzification TEXT NOT NULL,
                inference TEXT NOT NULL,
                defuzzification TEXT NOT NULL
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE $TABLE_NAME ADD COLUMN phoneType TEXT NOT NULL DEFAULT 'Handphone'")
        }
    }

    fun insert(record: SalesRecord): Long {
        val values = ContentValues().apply {
            put("dateMillis", record.dateMillis)
            put("phoneType", record.phoneType)
            put("sales", record.sales)
            put("stock", record.stock)
            put("demand", record.demand)
            put("riskLevel", record.riskLevel)
            put("zValue", record.zValue)
            put("fuzzification", record.fuzzification)
            put("inference", record.inference)
            put("defuzzification", record.defuzzification)
        }
        return writableDatabase.insert(TABLE_NAME, null, values)
    }

    fun readAll(): List<SalesRecord> {
        val records = mutableListOf<SalesRecord>()
        readableDatabase.query(
            TABLE_NAME,
            null,
            null,
            null,
            null,
            null,
            "dateMillis DESC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                records += SalesRecord(
                    id = cursor.getLong(cursor.getColumnIndexOrThrow("id")),
                    dateMillis = cursor.getLong(cursor.getColumnIndexOrThrow("dateMillis")),
                    phoneType = cursor.getString(cursor.getColumnIndexOrThrow("phoneType")),
                    sales = cursor.getInt(cursor.getColumnIndexOrThrow("sales")),
                    stock = cursor.getInt(cursor.getColumnIndexOrThrow("stock")),
                    demand = cursor.getInt(cursor.getColumnIndexOrThrow("demand")),
                    riskLevel = cursor.getString(cursor.getColumnIndexOrThrow("riskLevel")),
                    zValue = cursor.getDouble(cursor.getColumnIndexOrThrow("zValue")),
                    fuzzification = cursor.getString(cursor.getColumnIndexOrThrow("fuzzification")),
                    inference = cursor.getString(cursor.getColumnIndexOrThrow("inference")),
                    defuzzification = cursor.getString(cursor.getColumnIndexOrThrow("defuzzification"))
                )
            }
        }
        return records
    }

    companion object {
        private const val DB_NAME = "fuzzyrisk.db"
        private const val DB_VERSION = 2
        private const val TABLE_NAME = "sales_records"
    }
}
