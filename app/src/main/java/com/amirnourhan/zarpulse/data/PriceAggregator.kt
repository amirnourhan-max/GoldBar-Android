package com.amirnourhan.zarpulse.data

import kotlin.math.abs

object PriceAggregator {
    data class Result(
        val value: Long,
        val used: Int,
        val rejected: Int,
        val sourceLabel: String
    )

    fun aggregate(samples: List<SourceSample>, method: String, outlierPercent: Double): Result? {
        if (samples.isEmpty()) return null
        if (samples.size == 1) {
            val s = samples.first()
            return Result(s.value, 1, 0, s.source)
        }

        val medianValue = median(samples.map { it.value })
        val limit = (outlierPercent.coerceAtLeast(0.1) / 100.0)
        val filtered = samples.filter {
            if (medianValue == 0.0) true else abs(it.value - medianValue) / medianValue <= limit
        }.ifEmpty { samples }

        val value = when (method.uppercase()) {
            "MEDIAN" -> median(filtered.map { it.value }).toLong()
            "WEIGHTED" -> weightedMean(filtered)
            "MEAN" -> filtered.map { it.value }.average().toLong()
            else -> weightedMean(filtered)
        }

        val label = when {
            filtered.size == 1 -> filtered.first().source
            method.equals("MEDIAN", true) -> "میانه " + filtered.size + " منبع"
            method.equals("MEAN", true) -> "میانگین " + filtered.size + " منبع"
            method.equals("WEIGHTED", true) -> "میانگین وزنی " + filtered.size + " منبع"
            else -> "میانگین هوشمند " + filtered.size + " منبع"
        }
        return Result(value, filtered.size, samples.size - filtered.size, label)
    }

    private fun weightedMean(samples: List<SourceSample>): Long {
        val positive = samples.map { it.copy(weight = it.weight.coerceAtLeast(0.01)) }
        val totalWeight = positive.sumOf { it.weight }
        return (positive.sumOf { it.value.toDouble() * it.weight } / totalWeight).toLong()
    }

    private fun median(values: List<Long>): Double {
        val sorted = values.sorted()
        val middle = sorted.size / 2
        return if (sorted.size % 2 == 0) {
            (sorted[middle - 1].toDouble() + sorted[middle].toDouble()) / 2.0
        } else {
            sorted[middle].toDouble()
        }
    }
}
