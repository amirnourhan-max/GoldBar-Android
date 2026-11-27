package com.amirnourhan.zarpulse.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class PriceAggregatorTest {
    @Test
    fun smartAverageRejectsOutlier() {
        val result = PriceAggregator.aggregate(
            listOf(
                SourceSample(100_000, "A"),
                SourceSample(101_000, "B"),
                SourceSample(180_000, "bad")
            ),
            "SMART",
            3.0
        )
        assertNotNull(result)
        assertEquals(2, result!!.used)
        assertEquals(1, result.rejected)
    }

    @Test
    fun medianWorks() {
        val result = PriceAggregator.aggregate(
            listOf(SourceSample(90, "A"), SourceSample(100, "B"), SourceSample(110, "C")),
            "MEDIAN",
            50.0
        )
        assertEquals(100L, result!!.value)
    }
}
