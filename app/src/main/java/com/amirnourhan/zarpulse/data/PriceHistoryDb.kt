package com.amirnourhan.zarpulse.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class PricePoint(val time: Long, val value: Long, val source: String)

class PriceHistoryDb(context: Context) : SQLiteOpenHelper(context, "zar_pulse_history.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE prices(id INTEGER PRIMARY KEY AUTOINCREMENT, asset TEXT NOT NULL, value INTEGER NOT NULL, source TEXT, ts INTEGER NOT NULL)"
        )
        db.execSQL("CREATE INDEX idx_prices_asset_ts ON prices(asset, ts)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    fun record(asset: String, quote: Quote, now: Long = System.currentTimeMillis()) {
        val value = quote.value ?: return
        writableDatabase.insert("prices", null, ContentValues().apply {
            put("asset", asset)
            put("value", value)
            put("source", quote.source)
            put("ts", now)
        })
    }

    fun recordSnapshot(snapshot: MarketSnapshot) {
        val now = snapshot.updatedAt.takeIf { it > 0 } ?: System.currentTimeMillis()
        Assets.all.forEach { asset -> record(asset, snapshot.quoteFor(asset), now) }
        prune()
    }

    fun query(asset: String, since: Long, limit: Int = 1500): List<PricePoint> {
        val result = mutableListOf<PricePoint>()
        readableDatabase.query(
            "prices",
            arrayOf("ts", "value", "source"),
            "asset=? AND ts>=?",
            arrayOf(asset, since.toString()),
            null,
            null,
            "ts ASC",
            limit.toString()
        ).use { c ->
            while (c.moveToNext()) {
                result.add(PricePoint(c.getLong(0), c.getLong(1), c.getString(2).orEmpty()))
            }
        }
        return result
    }

    private fun prune() {
        val cutoff = System.currentTimeMillis() - 90L * 24L * 60L * 60L * 1000L
        writableDatabase.delete("prices", "ts<?", arrayOf(cutoff.toString()))
    }
}
