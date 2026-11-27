package com.amirnourhan.zarpulse.data

import android.content.Context
import android.os.SystemClock
import androidx.glance.appwidget.updateAll
import com.amirnourhan.zarpulse.widget.MarketWidget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MarketRepository(private val context: Context) {
    private val store = MarketStore(context)
    private val sourceStore = SourceStore(context)
    private val history = PriceHistoryDb(context)

    suspend fun refresh(): MarketSnapshot = withContext(Dispatchers.IO) {
        if (!sourceStore.hasAnyActiveSource()) {
            store.clear()
            val empty = MarketSnapshot()
            MarketWidget().updateAll(context)
            return@withContext empty
        }

        val previous = store.load()
        var snapshot = MarketSnapshot()
        var telegramOk = false
        var talaOk = false
        val samples = Assets.all.associateWith { mutableListOf<SourceSample>() }.toMutableMap()

        fun add(asset: String, quote: Quote?, name: String, weight: Double = 1.0) {
            quote?.value?.let { samples.getOrPut(asset) { mutableListOf() }.add(SourceSample(it, name, weight)) }
        }

        if (sourceStore.justEnabled) runCatching { TelegramPublicSource().fetch(sourceStore.justUrl) }.onSuccess { t ->
            telegramOk = t.hasAnyQuote()
            add(Assets.ABSHODEH, t.abshodeh, "JUST"); add(Assets.GRAM, t.gram, "JUST")
            add(Assets.GOLD18, t.gram?.copy(label = "طلای ۱۸"), "JUST")
            add(Assets.COIN_CASH, t.coinCash, "JUST"); add(Assets.COIN_HAVALEH, t.coinHavaleh, "JUST")
        }

        val apiKey = store.talaApiKey
        if (sourceStore.talaEnabled && apiKey.isNotBlank()) runCatching { TalaApiSource().fetch(apiKey, sourceStore.talaUrl) }.onSuccess { t ->
            talaOk = listOf(t.gold18, t.usd, t.eur).any { it?.value != null }
            add(Assets.GOLD18, t.gold18, "Tala.ir"); add(Assets.USD, t.usd, "Tala.ir"); add(Assets.EUR, t.eur, "Tala.ir")
        }

        val fetcher = GenericSourceFetcher()
        sourceStore.loadSources().filter { it.enabled }.forEach { source ->
            val started = SystemClock.elapsedRealtime()
            runCatching { fetcher.fetch(source) }.onSuccess { value ->
                sourceStore.saveHealth(source.id, SourceHealth(true, value, SystemClock.elapsedRealtime()-started, System.currentTimeMillis(), ""))
                if (source.includeInAverage) samples.getOrPut(source.asset) { mutableListOf() }.add(SourceSample(value, source.name, source.weight))
            }.onFailure { error ->
                sourceStore.saveHealth(source.id, SourceHealth(false, sourceStore.health(source.id).lastValue,
                    SystemClock.elapsedRealtime()-started, System.currentTimeMillis(), error.message ?: "خطا"))
            }
        }

        var anyFresh = false
        Assets.all.forEach { asset ->
            val result = PriceAggregator.aggregate(samples[asset].orEmpty(), sourceStore.aggregationMethod, sourceStore.outlierPercent) ?: return@forEach
            val old = previous.quoteFor(asset)
            val direction = when { old.value == null -> 0; result.value > old.value -> 1; result.value < old.value -> -1; else -> 0 }
            snapshot = snapshot.withQuote(asset, Quote(Assets.label(asset), result.value,
                if (asset == Assets.OUNCE) "USD" else "تومان", direction, result.sourceLabel))
            anyFresh = true
        }

        if (!anyFresh) {
            store.clear()
            MarketWidget().updateAll(context)
            return@withContext MarketSnapshot()
        }

        val now = System.currentTimeMillis()
        snapshot = snapshot.copy(updatedAt = now, telegramOk = telegramOk, talaOk = talaOk)
        val changed = Assets.all.any { snapshot.quoteFor(it).value != previous.quoteFor(it).value }
        store.save(snapshot)
        history.recordSnapshot(snapshot)
        NotificationHelper.evaluate(context, snapshot)

        if (sourceStore.refreshMode != "CHANGE" || changed) MarketWidget().updateAll(context)
        snapshot
    }
}
