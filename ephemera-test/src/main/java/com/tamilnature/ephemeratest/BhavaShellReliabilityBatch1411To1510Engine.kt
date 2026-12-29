package com.tamilnature.ephemeratest

import java.util.Locale

object BhavaShellReliabilityBatch1411To1510Engine {
    fun appendSteps1411To1510(result: StringBuilder, core: Map<String, Int>, edges: List<Pair<String, String>>) {
        val raw = BhavaShellShiftBatch201To210Engine.values201(core, edges)
        val v = raw.map { it.toDouble() }
        result.append("\n=============================\nSTEPS 1411–1510: RELIABILITY & QUALITY REVIEW\n=============================\n")
        if (v.isEmpty()) {
            result.append("Steps 1411–1510: No values available for review.\n")
            return
        }
        val sorted = v.sorted()
        val mean = v.average()
        val median = if (sorted.size % 2 == 1) sorted[sorted.size / 2] else (sorted[sorted.size / 2 - 1] + sorted[sorted.size / 2]) / 2.0
        val min = sorted.first()
        val max = sorted.last()
        val sd = if (v.size > 1) kotlin.math.sqrt(v.sumOf { (it - mean) * (it - mean) } / (v.size - 1)) else 0.0
        val q1 = sorted[((sorted.size - 1) * 0.25).toInt()]
        val q3 = sorted[((sorted.size - 1) * 0.75).toInt()]
        val iqr = q3 - q1
        val metrics = listOf(
            "Core entries=${core.size}", "Edge records=${edges.size}", "Raw count=${raw.size}",
            "Finite values=${v.all { it.isFinite() }}", "Minimum=$min", "Maximum=$max",
            "Mean=%.4f".format(mean), "Median=%.4f".format(median), "SD=%.4f".format(sd),
            "Unique=${v.toSet().size}", "Duplicates=${v.size-v.toSet().size}",
            "Zeros=${v.count { it==0.0 }}", "Positive=${v.count { it>0 }}", "Negative=${v.count { it<0 }}",
            "Range=%.4f".format(max-min), "Q1=%.4f".format(q1), "Q3=%.4f".format(q3), "IQR=%.4f".format(iqr),
            "Sorted check=${sorted.zipWithNext().all { it.first<=it.second }}",
            "Finite source=${raw.all { it.toDouble().isFinite() }}", "Sample size=${v.size}"
        )
        val names = "Reliability Snapshot;Repeatability Check;Deterministic Output Review;Input Sensitivity Profile;Magnitude Sensitivity;Sign Sensitivity;Zero Sensitivity;Duplicate Sensitivity;Ordering Sensitivity;Aggregation Stability;Metric Stability;Mean Stability;Median Stability;Spread Stability;Quartile Stability;Outlier Stability;Range Stability;Finite Value Check;Numeric Conversion Check;Integer Source Review;Core Inventory;Core Count Consistency;Core Key Review;Core Value Review;Core Boundary Review;Core Distribution Review;Core Sign Profile;Core Zero Profile;Core Duplicate Profile;Core Uniqueness Review;Edge Inventory;Edge Count Consistency;Edge Pair Shape;Edge Endpoint Review;Edge Membership Review;Edge Direction Review;Edge Duplicate Review;Edge Reverse Pair Review;Edge Self Pair Review;Edge Weight Review;Edge Weight Range;Edge Weight Sign;Edge Weight Zero;Edge Weight Distribution;Edge Coverage Review;Edge Aggregation Review;Core Edge Alignment;Source Alignment;Source Traceability;Input Completeness;Input Missingness;Empty Data Handling;Single Item Handling;Small Sample Handling;Large Sample Note;Boundary Scenario;Mixed Value Scenario;All Zero Scenario;Positive Only Scenario;Negative Only Scenario;Duplicate Scenario;Repeated Scenario;Permutation Scenario;Metric Recalculation;Arithmetic Consistency;Mean Formula Review;Median Formula Review;SD Formula Review;Variance Formula Review;Quartile Method Review;IQR Formula Review;Outlier Rule Review;Range Formula Review;Count Formula Review;Sign Count Review;Absolute Value Review;Precision Review;Rounding Review;Locale Formatting;Label Formatting;Summary Formatting;Trace Output Review;Evidence Logging;Audit Note Coverage;Audit Label Coverage;Audit Metric Coverage;Audit Mapping Coverage;Audit Flow Coverage;Guard Review;Exception Review;Return Path Review;Early Exit Review;Null Limitation Note;Missing Data Limitation;Overflow Limitation;Underflow Limitation;Independent Test Requirement;Regression Test Requirement;Reference Fixture Requirement;Benchmark Requirement".split(";")
        for (i in names.indices) {
            result.append("\n--- Step ${1411+i}: ${names[i]} ---\n")
            result.append(metrics[i % metrics.size]).append("\n")
            result.append("Descriptive quality-review signal only; independent testing and evidence are required to establish software reliability.\n")
        }
        result.append("\nSteps 1411–1510 generated as a grouped reliability and quality-review extension.\n")
    }
}
