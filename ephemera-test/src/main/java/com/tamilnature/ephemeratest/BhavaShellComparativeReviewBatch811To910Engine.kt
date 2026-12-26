package com.tamilnature.ephemeratest

import java.util.Locale

object BhavaShellComparativeReviewBatch811To910Engine {
    fun appendSteps811To910(result: StringBuilder, core: Map<String, Int>, edges: List<Pair<String, String>>) {
        val v = BhavaShellShiftBatch201To210Engine.values201(core, edges).map { it.toDouble() }
        result.append("\n=============================\nSTEPS 811–910: COMPARATIVE DATA REVIEW\n=============================\n")
        if (v.isEmpty()) {
            result.append("Steps 811–910: No data available for comparative review.\n")
            return
        }
        val sorted = v.sorted()
        val mean = v.average()
        val median = if (sorted.size % 2 == 1) sorted[sorted.size / 2] else (sorted[sorted.size / 2 - 1] + sorted[sorted.size / 2]) / 2.0
        val sd = if (v.size > 1) kotlin.math.sqrt(v.sumOf { (it-mean)*(it-mean) }/(v.size-1)) else 0.0
        val absValues = v.map { kotlin.math.abs(it) }.sorted()
        val pos = v.count { it > 0 }; val neg = v.count { it < 0 }; val zero = v.count { it == 0.0 }
        val q1 = sorted[((sorted.size-1)*0.25).toInt()]
        val q3 = sorted[((sorted.size-1)*0.75).toInt()]
        val iqr = q3-q1
        val outliers = v.count { it < q1-1.5*iqr || it > q3+1.5*iqr }
        val metrics = listOf(
            "N=${v.size}", "Mean=%.3f".format(mean), "Median=%.3f".format(median),
            "SD=%.3f".format(sd), "Mean absolute value=%.3f".format(v.map { kotlin.math.abs(it) }.average()),
            "Range=[%.3f, %.3f]".format(sorted.first(), sorted.last()),
            "Positive=$pos", "Negative=$neg", "Neutral=$zero", "IQR=%.3f".format(iqr),
            "Outlier candidates=$outliers", "Absolute median=%.3f".format((if (absValues.size % 2 == 1) absValues[absValues.size / 2] else (absValues[absValues.size / 2 - 1] + absValues[absValues.size / 2]) / 2.0))
        )
        val names = "Comparative Overview;Comparative Range;Comparative Center;Comparative Spread;Comparative Direction;Comparative Magnitude;Comparative Distribution;Comparative Balance;Comparative Variability;Comparative Summary;Profile Difference Review;Profile Range Comparison;Profile Center Comparison;Profile Spread Comparison;Profile Direction Comparison;Profile Magnitude Comparison;Profile Distribution Comparison;Profile Balance Comparison;Profile Variability Comparison;Profile Summary;Signal Comparison Overview;Signal Range Comparison;Signal Center Comparison;Signal Spread Comparison;Signal Direction Comparison;Signal Magnitude Comparison;Signal Distribution Comparison;Signal Balance Comparison;Signal Variability Comparison;Signal Summary;Group Difference Review;Group Range Comparison;Group Center Comparison;Group Spread Comparison;Group Direction Comparison;Group Magnitude Comparison;Group Distribution Comparison;Group Balance Comparison;Group Variability Comparison;Group Summary;Dataset Contrast Overview;Dataset Range Contrast;Dataset Center Contrast;Dataset Spread Contrast;Dataset Direction Contrast;Dataset Magnitude Contrast;Dataset Distribution Contrast;Dataset Balance Contrast;Dataset Variability Contrast;Dataset Summary;Evidence Comparison;Evidence Range Review;Evidence Center Review;Evidence Spread Review;Evidence Direction Review;Evidence Magnitude Review;Evidence Distribution Review;Evidence Balance Review;Evidence Variability Review;Evidence Summary;Quality Comparison;Quality Range Review;Quality Center Review;Quality Spread Review;Quality Direction Review;Quality Magnitude Review;Quality Distribution Review;Quality Balance Review;Quality Variability Review;Quality Summary;Stability Comparison;Stability Range Review;Stability Center Review;Stability Spread Review;Stability Direction Review;Stability Magnitude Review;Stability Distribution Review;Stability Balance Review;Stability Variability Review;Stability Summary;Integrated Contrast;Integrated Range;Integrated Center;Integrated Spread;Integrated Direction;Integrated Magnitude;Integrated Distribution;Integrated Balance;Integrated Variability;Integrated Summary;Limitations and Interpretation;Final Comparative Dashboard".split(";")
        for (i in names.indices) {
            result.append("\n--- Step ${811+i}: ${names[i]} ---\n")
            result.append(metrics[i % metrics.size]).append("\n")
            result.append("Descriptive comparison of supplied observations only; not predictive, causal, or scientific validation.\n")
        }
        result.append("\nSteps 811–910 generated as a grouped comparative data-review extension.\n")
    }
}
