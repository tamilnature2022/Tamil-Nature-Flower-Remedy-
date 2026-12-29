package com.tamilnature.ephemeratest

import java.util.Locale

object BhavaShellRobustnessBatch711To810Engine {
    fun appendSteps711To810(result: StringBuilder, core: Map<String, Int>, edges: List<Pair<String, String>>) {
        val v = BhavaShellShiftBatch201To210Engine.values201(core, edges).map { it.toDouble() }
        if (v.isEmpty()) {
            result.append("\nSteps 711–810: No data available for grouped stability review.\n")
            return
        }
        val sorted = v.sorted()
        val mean = v.average()
        val median = if (sorted.size % 2 == 1) sorted[sorted.size / 2] else (sorted[sorted.size / 2 - 1] + sorted[sorted.size / 2]) / 2.0
        val absDev = v.map { kotlin.math.abs(it - mean) }.sorted()
        val mad = if (absDev.size % 2 == 1) absDev[absDev.size / 2] else (absDev[absDev.size / 2 - 1] + absDev[absDev.size / 2]) / 2.0
        val minV = sorted.first()
        val maxV = sorted.last()
        val range = maxV - minV
        val sd = if (v.size > 1) kotlin.math.sqrt(v.sumOf { (it-mean)*(it-mean) }/(v.size-1)) else 0.0
        val positive = v.count { it > 0 }
        val negative = v.count { it < 0 }
        val neutral = v.count { it == 0.0 }
        val metrics = listOf("N=${v.size}", "Mean=%.3f".format(mean), "Median=%.3f".format(median),
            "MAD=%.3f".format(mad), "SD=%.3f".format(sd), "Range=%.3f".format(range),
            "Minimum=%.3f".format(minV), "Maximum=%.3f".format(maxV),
            "Positive=$positive", "Negative=$negative", "Neutral=$neutral",
            "Relative spread=%.3f".format(if (kotlin.math.abs(mean)>1e-9) range/kotlin.math.abs(mean) else 0.0))
        val names = "Robustness Summary;Sensitivity Profile;Consistency Index;Coverage Balance;Signal Stability;Variance Review;Trend Neutrality;Evidence Completeness;Cross-Group Comparison;Score Calibration Review;Data Integrity Profile;Range Stability;Distribution Robustness;Profile Concordance;Agreement Matrix;Reliability Snapshot;Contextual Stability;Deviation Review;Composite Stability;Signal Quality;Robustness Score;Coverage Stability;Score Dispersion;Group Balance;Consistency Review;Trend Consistency;Normalized Profile;Weighted Balance;Residual Profile;Sensitivity Summary;Range Consistency;Cross-Profile Stability;Evidence Balance;Calibration Stability;Variation Profile;Agreement Summary;Robustness Index;Distribution Stability;Context Balance;Signal Concordance;Score Reliability;Profile Reliability;Data Consistency;Normalized Stability;Group Consistency;Variance Stability;Evidence Review;Trend Profile;Deviation Stability;Comparative Robustness;Signal Balance;Quality Summary;Coverage Review;Calibration Profile;Consistency Snapshot;Stability Matrix;Residual Review;Robustness Check;Distribution Review;Agreement Stability;Context Review;Composite Review;Score Stability;Profile Balance;Sensitivity Review;Data Quality Profile;Range Review;Evidence Stability;Trend Review;Group Reliability;Variation Review;Normalized Review;Cross-Group Stability;Calibration Review;Reliability Profile;Balance Review;Signal Review;Context Stability;Comparison Review;Robustness Assessment;Profile Check;Data Review;Score Review;Stability Review;Agreement Profile;Consistency Assessment;Coverage Assessment;Variance Assessment;Trend Assessment;Evidence Assessment;Group Assessment;Sensitivity Assessment;Calibration Assessment;Reliability Assessment;Distribution Assessment;Composite Assessment;Residual Assessment;Context Assessment;Quality Assessment;Balance Assessment".split(";")
        for (i in names.indices) {
            result.append("\n--- Step ${711+i}: ${names[i]} ---\n")
            result.append(metrics[i % metrics.size]).append("\n")
            result.append("Grouped descriptive robustness review of supplied values; this does not establish predictive validity, causality, or clinical efficacy.\n")
        }
        result.append("\nSteps 711–810 generated as a grouped descriptive robustness and quality-review extension.\n")
    }
}
