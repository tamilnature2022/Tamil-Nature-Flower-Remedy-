package com.tamilnature.ephemeratest

/**
 * Shared descriptive statistics for the extended Bhava report batches.
 * Keeps the existing sample-variance and percentile-index conventions.
 */
object BhavaDescriptiveMetricsEngine {
    fun metrics(raw: List<Double>, edgeCount: Int, coreCount: Int): List<String> {
        require(raw.isNotEmpty()) { "At least one finite observation is required" }
        val sorted = raw.sorted()
        val mean = raw.average()
        val variance = if (raw.size > 1) raw.sumOf { (it - mean) * (it - mean) } / (raw.size - 1) else 0.0
        val sd = kotlin.math.sqrt(variance)
        val median = if (sorted.size % 2 == 1) {
            sorted[sorted.size / 2]
        } else {
            (sorted[sorted.size / 2 - 1] + sorted[sorted.size / 2]) / 2.0
        }
        val minV = sorted.first()
        val maxV = sorted.last()
        val range = maxV - minV
        val q1 = sorted[((sorted.size - 1) * 0.25).toInt()]
        val q3 = sorted[((sorted.size - 1) * 0.75).toInt()]
        return listOf(
            "Count=${raw.size}",
            "Mean=%.4f".format(mean),
            "Median=%.4f".format(median),
            "SD=%.4f".format(sd),
            "Variance=%.4f".format(variance),
            "Min=%.4f".format(minV),
            "Max=%.4f".format(maxV),
            "Range=%.4f".format(range),
            "Q1=%.4f".format(q1),
            "Q3=%.4f".format(q3),
            "IQR=%.4f".format(q3 - q1),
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
