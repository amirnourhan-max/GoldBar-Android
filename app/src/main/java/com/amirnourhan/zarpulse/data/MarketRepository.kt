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
        val previous = store.load()
        var snapshot = previous
        var telegramOk = false
        var talaOk = false
        val samples = Assets.all.associateWith { mutableListOf<SourceSample>() }.toMutableMap()

        fun add(asset: String, quote: Quote?, name: String, weight: Double = 1.0) {
            val value = quote?.value ?: return
            samples.getOrPut(asset) { mutableListOf() }.add(SourceSample(value, name, weight))
        }

        runCatching { if (!sourceStore.justEnabled) error("JUST disabled") else TelegramPublicSource().fetch(sourceStore.justUrl) }
            .onSuccess { t ->
                telegramOk = t.hasAnyQuote()
                add(Assets.ABSHODEH, t.abshodeh, "JUST")
                add(Assets.GRAM, t.gram, "JUST")
                add(Assets.GOLD18, t.gram?.copy(label = "طلای ۱۸"), "JUST")
                add(Assets.COIN_CASH, t.coinCash, "JUST")
                add(Assets.COIN_HAVALEH, t.coinHavaleh, "JUST")
            }

        val apiKey = store.talaApiKey
        if (sourceStore.talaEnabled && apiKey.isNotBlank()) {
            runCatching { TalaApiSource().fetch(apiKey, sourceStore.talaUrl) }
                .onSuccess { t ->
                    talaOk = listOf(t.gold18, t.usd, t.eur).any { it?.value != null }
                    add(Assets.GOLD18, t.gold18, "Tala.ir")
                    add(Assets.USD, t.usd, "Tala.ir")
                    add(Assets.EUR, t.eur, "Tala.ir")
                }
        }

        val fetcher = GenericSourceFetcher()
        sourceStore.loadSources().filter { it.enabled }.forEach { source ->
            val started = SystemClock.elapsedRealtime()
            runCatching { fetcher.fetch(source) }
                .onSuccess { value ->
                    val latency = SystemClock.elapsedRealtime() - started
                    sourceStore.saveHealth(
                        source.id,
                        SourceHealth(true, value, latency, System.currentTimeMillis(), "")
                    )
                    if (source.includeInAverage) {
                        samples.getOrPut(source.asset) { mutableListOf() }
                            .add(SourceSample(value, source.name, source.weight))
                    }
                }
                .onFailure { error ->
                    sourceStore.saveHealth(
                        source.id,
                        SourceHealth(
                            ok = false,
                            lastValue = sourceStore.health(source.id).lastValue,
                            latencyMs = SystemClock.elapsedRealtime() - started,
                            checkedAt = System.currentTimeMillis(),
                            error = error.message ?: "خطای نامشخص"
                        )
                    )
                }
        }

        val method = sourceStore.aggregationMethod
        val outlier = sourceStore.outlierPercent
        var anyFresh = false

        Assets.all.forEach { asset ->
            val result = PriceAggregator.aggregate(samples[asset].orEmpty(), method, outlier) ?: return@forEach
            val old = previous.quoteFor(asset)
            val direction = when {
                old.value == null -> 0
                result.value > old.value -> 1
                result.value < old.value -> -1
                else -> 0
            }
            val quote = Quote(
                label = Assets.label(asset),
                value = result.value,
                unit = if (asset == Assets.OUNCE) "USD" else "تومان",
                direction = direction,
                source = result.sourceLabel
            )
            snapshot = snapshot.withQuote(asset, quote)
            anyFresh = true
        }

        snapshot = snapshot.copy(
            updatedAt = if (anyFresh) System.currentTimeMillis() else previous.updatedAt,
            telegramOk = telegramOk,
            talaOk = talaOk
        )

        store.save(snapshot)
        if (anyFresh) {
            history.recordSnapshot(snapshot)
            NotificationHelper.evaluate(context, snapshot)
        }
        MarketWidget().updateAll(context)
        snapshot
    }
}
