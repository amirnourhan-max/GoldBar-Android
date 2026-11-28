package com.amirnourhan.zarpulse.data
import android.content.ContentValues
import android.content.Context
import android.database.sqlite.*
data class PricePoint(val time:Long,val value:Long,val source:String)
class PriceHistoryDb(context:Context):SQLiteOpenHelper(context,"zar_pulse_history.db",null,2) {
 override fun onCreate(db:SQLiteDatabase) { db.execSQL("CREATE TABLE prices(id INTEGER PRIMARY KEY AUTOINCREMENT,asset TEXT NOT NULL,value INTEGER NOT NULL,source TEXT,ts INTEGER NOT NULL)");db.execSQL("CREATE INDEX idx_prices_asset_ts ON prices(asset,ts)");sources(db) }
 private fun sources(db:SQLiteDatabase) { db.execSQL("CREATE TABLE IF NOT EXISTS source_prices(asset TEXT,source_id TEXT,value INTEGER,ts INTEGER)");db.execSQL("CREATE INDEX IF NOT EXISTS source_ts ON source_prices(asset,ts)") }
 override fun onUpgrade(db:SQLiteDatabase,oldVersion:Int,newVersion:Int) { sources(db);if(oldVersion<2) db.execSQL("UPDATE prices SET value=value*100 WHERE asset='ounce'") }
 fun record(a:String,q:Quote,now:Long) { if(q.value==null||q.cached) return;writableDatabase.insert("prices",null,ContentValues().apply { put("asset",a);put("value",q.value);put("source",q.source);put("ts",now) }) }
 fun recordSource(a:String,s:SourceSample,now:Long) { writableDatabase.insert("source_prices",null,ContentValues().apply { put("asset",a);put("source_id",s.id);put("value",s.value);put("ts",now) }) }
 fun query(a:String,since:Long,limit:Int=1500,until:Long=System.currentTimeMillis()):List<PricePoint> = buildList {
  val bucket=((until-since)/limit).coerceAtLeast(1)
  readableDatabase.rawQuery("SELECT MAX(ts),AVG(value),source FROM prices WHERE asset=? AND ts>=? AND ts<=? GROUP BY ((ts-?)/?) ORDER BY MAX(ts)",arrayOf(a,since.toString(),until.toString(),since.toString(),bucket.toString())).use { c->while(c.moveToNext()) add(PricePoint(c.getLong(0),c.getLong(1),c.getString(2).orEmpty())) }
 }
 fun baseline(a:String,at:Long):Long?=readableDatabase.rawQuery("SELECT value FROM prices WHERE asset=? AND ts<=? AND ts>=? ORDER BY ts DESC LIMIT 1",arrayOf(a,at.toString(),(at-90000).toString())).use { if(it.moveToFirst()) it.getLong(0) else null }
 fun comparison(a:String,since:Long,until:Long=System.currentTimeMillis()):Map<String,Long> = buildMap { readableDatabase.rawQuery("SELECT source_id,value,MAX(ts) FROM source_prices WHERE asset=? AND ts>=? AND ts<=? GROUP BY source_id",arrayOf(a,since.toString(),until.toString())).use { while(it.moveToNext()) put(it.getString(0),it.getLong(1)) } }
 fun clear() { writableDatabase.execSQL("DELETE FROM prices");writableDatabase.execSQL("DELETE FROM source_prices") }
 fun prune() { val t=(System.currentTimeMillis()-90L*86400000).toString();writableDatabase.delete("prices","ts<?",arrayOf(t));writableDatabase.delete("source_prices","ts<?",arrayOf(t)) }
}
