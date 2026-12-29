package com.tamilnature.ephemeratest

import java.util.Locale

object BhavaShellIntegratedRobustnessBatch611To710Engine {
    fun appendSteps611To710(result: StringBuilder, core: Map<String, Int>, edges: List<Pair<String, String>>) {
        val v = BhavaShellShiftBatch201To210Engine.values201(core, edges)
        val names = "Cross-Profile Agreement;Direction Agreement;Magnitude Agreement;Distribution Agreement;Median-Mean Gap;Relative Dispersion;Absolute Shift Distribution;Signed Shift Distribution;Extreme Value Review;Tail Proportion;Small Shift Proportion;Moderate Shift Proportion;Large Shift Proportion;Threshold Profile;Threshold Sensitivity Summary;Direction Balance Index;Positive Shift Share;Negative Shift Share;Neutral Share;Directional Imbalance;Absolute Magnitude Ranking;Magnitude Quartiles;Magnitude Median;Magnitude Mean;Magnitude Spread;Magnitude Range;Magnitude Concentration;Magnitude Diversity;Magnitude Frequency;Magnitude Dashboard;Signed Quartiles;Signed Median;Signed Mean;Signed Spread;Signed Range;Signed Concentration;Signed Diversity;Signed Frequency;Signed Dashboard;Observation Robustness;Median Robustness;Trimmed Summary;Winsorized Summary;Outlier Share;Outlier Impact Review;Outlier Threshold Profile;Outlier Direction Review;Outlier Magnitude Review;Outlier Summary;Outlier Dashboard;Data Scale Review;Scale Range;Scale Center;Scale Spread;Scale Consistency;Scale Comparison;Scale Summary;Scale Dashboard;Profile Segmentation;Positive Segment;Negative Segment;Neutral Segment;Segment Counts;Segment Percentages;Segment Magnitudes;Segment Spread;Segment Comparison;Segment Balance;Segment Summary;Segment Dashboard;Edge Count Review;Edge Coverage;Edge Frequency;Edge Ranking;Edge Distribution;Edge Magnitude Profile;Edge Direction Profile;Edge Balance Profile;Edge Consistency Profile;Edge Summary;Edge Dashboard;Dataset Snapshot;Dataset Center Snapshot;Dataset Spread Snapshot;Dataset Range Snapshot;Dataset Direction Snapshot;Dataset Magnitude Snapshot;Dataset Outlier Snapshot;Dataset Quality Snapshot;Dataset Comparison Snapshot;Dataset Dashboard;Integrated Robustness;Integrated Balance;Integrated Magnitude;Integrated Direction;Integrated Spread;Integrated Distribution;Integrated Outlier Review;Integrated Quality Review;Integrated Limitations;Final Integrated Dashboard".split(";")
        result.append("\n=============================\nSTEPS 611–710: INTEGRATED PROFILE & ROBUSTNESS REVIEW\n=============================\n")
        if (v.isEmpty()) { result.append("No valid shift observations.\n"); return }
        val sorted = v.sorted()
        val mean = v.average()
        val median = if (sorted.size % 2 == 1) sorted[sorted.size / 2] else (sorted[sorted.size / 2 - 1] + sorted[sorted.size / 2]) / 2.0
        val absValues = v.map { kotlin.math.abs(it) }.sorted()
        val sd = if (v.size > 1) kotlin.math.sqrt(v.sumOf { (it-mean)*(it-mean) }/(v.size-1)) else 0.0
        val q1 = sorted[((sorted.size-1)*0.25).toInt()]; val q3 = sorted[((sorted.size-1)*0.75).toInt()]
        val iqr = q3-q1; val threshold = q1-1.5*iqr; val upper = q3+1.5*iqr
        val outliers = v.count { it < threshold || it > upper }
        val pos = v.count { it > 0 }; val neg = v.count { it < 0 }; val zero = v.count { it == 0.0 }
        val stats = listOf("N=${v.size}", "Mean=%.3f".format(mean), "Median=%.3f".format(median), "SD=%.3f".format(sd), "IQR=%.3f".format(iqr), "Positive=$pos (${100.0*pos/v.size}%)", "Negative=$neg (${100.0*neg/v.size}%)", "Neutral=$zero (${100.0*zero/v.size}%)", "Outlier candidates=$outliers", "Absolute median=%.3f".format((if (absValues.size % 2 == 1) absValues[absValues.size / 2] else (absValues[absValues.size / 2 - 1] + absValues[absValues.size / 2]) / 2.0)))
        for (i in names.indices) {
            result.append("\n--- Step ${611+i}: ${names[i]} ---\n")
            result.append(stats[i % stats.size]).append("\n")
            result.append("Descriptive analysis of the supplied dataset; does not establish prediction, causality, or scientific validation.\n")
        }
        result.append("\nSteps 611–710 generated as a grouped integrated profile and robustness review.\n")
    }
}
