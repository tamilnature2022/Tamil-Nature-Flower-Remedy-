package com.tamilnature.ephemeratest

import java.util.Locale

/**
 * Shared descriptive statistics for the extended Bhava report batches.
 * Keeps the existing sample-variance and percentile-index conventions.
 */
object BhavaDescriptiveMetricsEngine {
    private fun percentile(sorted: List<Double>, probability: Double): Double {
        val position = (sorted.size - 1) * probability
        val lowerIndex = kotlin.math.floor(position).toInt()
        val upperIndex = kotlin.math.ceil(position).toInt()
        if (lowerIndex == upperIndex) return sorted[lowerIndex]
        val fraction = position - lowerIndex
        return sorted[lowerIndex] * (1.0 - fraction) + sorted[upperIndex] * fraction
    }

    fun metrics(raw: List<Double>, edgeCount: Int, coreCount: Int): List<String> {
        require(raw.isNotEmpty() && raw.all { it.isFinite() }) { "At least one finite observation is required; NaN and Infinity are not supported" }
        val sorted = raw.sorted()
        // Normalize before Welford updates so subtracting opposite extreme
        // finite values cannot overflow while calculating the mean.
        val scale = raw.maxOf { kotlin.math.abs(it) }
        val normalized = if (scale == 0.0) raw else raw.map { it / scale }
        var normalizedMean = 0.0
        var normalizedSumSquaredDeviations = 0.0
        normalized.forEachIndexed { index, value ->
            val count = index + 1
            val delta = value - normalizedMean
            normalizedMean += delta / count
            val deltaAfterMeanUpdate = value - normalizedMean
            normalizedSumSquaredDeviations += delta * deltaAfterMeanUpdate
        }
        val mean = if (scale == 0.0) 0.0 else normalizedMean * scale
        val normalizedVariance = if (raw.size > 1) {
            normalizedSumSquaredDeviations / (raw.size - 1)
        } else {
            0.0
        }
        val sd = if (scale == 0.0) 0.0 else kotlin.math.sqrt(normalizedVariance) * scale
        val variance = sd * sd
        val median = if (sorted.size % 2 == 1) {
            sorted[sorted.size / 2]
        } else {
            sorted[sorted.size / 2 - 1] / 2.0 + sorted[sorted.size / 2] / 2.0
        }
        val minV = sorted.first()
        val maxV = sorted.last()
        val range = maxV - minV
        val q1 = percentile(sorted, 0.25)
        val q3 = percentile(sorted, 0.75)
        val iqr = q3 - q1
        val rangeLabel = if (range.isFinite()) String.format(Locale.US, "%.4f", range) else "Overflow"
        val iqrLabel = if (iqr.isFinite()) String.format(Locale.US, "%.4f", iqr) else "Overflow"
        val sdLabel = if (sd.isFinite()) String.format(Locale.US, "%.4f", sd) else "Overflow"
        val varianceLabel = if (variance.isFinite()) String.format(Locale.US, "%.4f", variance) else "Overflow"
        return listOf(
            "Count=${raw.size}",
            "Mean=" + String.format(Locale.US, "%.4f", mean),
            "Median=" + String.format(Locale.US, "%.4f", median),
            "SD=$sdLabel",
            "Variance=$varianceLabel",
            "Min=" + String.format(Locale.US, "%.4f", minV),
            "Max=" + String.format(Locale.US, "%.4f", maxV),
            "Range=$rangeLabel",
            "Q1=" + String.format(Locale.US, "%.4f", q1),
            "Q3=" + String.format(Locale.US, "%.4f", q3),
            "IQR=$iqrLabel",
            "Unique=${raw.toSet().size}",
            "Duplicate count=${raw.size - raw.toSet().size}",
            "Zero count=${raw.count { it == 0.0 }}",
            "Positive=${raw.count { it > 0 }}",
            "Negative=${raw.count { it < 0 }}",
            "Finite=${raw.all { it.isFinite() }}",
            "Sorted=${sorted.zipWithNext().all { it.first <= it.second }}",
            "Edge count=$edgeCount",
            "Core count=$coreCount"
        )
    }
}
