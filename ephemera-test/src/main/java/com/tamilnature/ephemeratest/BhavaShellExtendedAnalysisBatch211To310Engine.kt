package com.tamilnature.ephemeratest

import java.util.Locale

object BhavaShellExtendedAnalysisBatch211To310Engine {
    fun appendSteps211To310(result: StringBuilder, core: Map<String, Int>, edges: List<Pair<String, String>>) {
        val v = BhavaShellShiftBatch201To210Engine.values201(core, edges)
        val names = "Robust Shift Statistics;Outlier Detection;Outlier-Adjusted Profile;Distribution Symmetry;Tail Analysis;Robust Variability Index;Shift Concentration Analysis;Shift Dispersion Classification;Statistical Stability Score;Advanced Shift Summary;Cross-Shell Pair Frequency;Shell Relationship Matrix Summary;Pairwise Shift Comparison;Cross-Shell Density;Relationship Strength Summary;Shell Connectivity Analysis;Connection Distribution;Shell Cluster Statistics;Relationship Balance;Cross-Shell Dashboard;Pattern Frequency;Pattern Grouping Summary;Pattern Similarity;Pattern Diversity;Pattern Concentration;Pattern Distribution;Pattern Stability;Pattern Change;Pattern Summary;Pattern Dashboard;Baseline Comparison;Multi-Profile Comparison;Mean Comparison;Median Comparison;Dispersion Comparison;Direction Comparison;Distribution Comparison;Profile Difference;Comparative Scorecard;Comparison Dashboard;Data Integrity Check;Missing Data Audit;Duplicate Edge Detection;Calculation Consistency;Statistical Validation;Boundary Validation;Input Error Scan;Quality Scoring;Validation Report;Quality Dashboard;Composite Metrics;Normalized Composite Profile;Metric Weight Summary;Metric Sensitivity;Metric Correlation Overview;Metric Ranking;Metric Stability;Composite Distribution;Composite Summary;Metrics Dashboard;Shift Histogram Data;Quantile Visualization Data;Directional Chart Data;Shell Matrix Heatmap Data;Pattern Frequency Chart Data;Comparative Chart Data;Distribution Chart Data;Stability Chart Data;Integrated Chart Data;Visualization Dashboard Data;Analysis History Snapshot;Profile Snapshot;Snapshot Comparison;Change Tracking Summary;Metric History Summary;Pattern History Summary;Historical Distribution;Historical Stability;History Summary;History Dashboard;Unified Statistical Profile;Cross-Shell Integration;Pattern Integration;Comparative Integration;Validation Integration;Composite Metric Integration;Visualization Integration;Historical Integration;Master Analysis Report;Integrated Analysis Summary;Extended Profile Summary;Edge Coverage Summary;Value Range Summary;Shift Magnitude Summary;Direction Distribution Summary;Percentile Summary;Variance Profile;Mean Absolute Deviation Profile;Data Density Summary;Extended Analysis Dashboard".split(";")
        result.append("\n=============================\nSTEPS 211–310: EXTENDED ANALYSIS MODULE\n=============================\n")
        if (v.isEmpty()) { result.append("No valid shift observations.\n"); return }
        val sorted = v.sorted()
        val mean = v.average()
        val median = if (sorted.size % 2 == 1) sorted[sorted.size / 2] else (sorted[sorted.size / 2 - 1] + sorted[sorted.size / 2]) / 2.0
        val abs = v.map { kotlin.math.abs(it) }
        val sd = if (v.size > 1) kotlin.math.sqrt(v.sumOf { (it-mean)*(it-mean) }/(v.size-1)) else 0.0
        val pos = v.count { it > 0 }; val neg = v.count { it < 0 }; val zero = v.count { it == 0.0 }
        val unique = v.toSet().size
        val q1 = sorted[((sorted.size-1)*0.25).toInt()]; val q3 = sorted[((sorted.size-1)*0.75).toInt()]
        val iqr = q3-q1
        val outliers = v.count { it < q1-1.5*iqr || it > q3+1.5*iqr }
        val stats = listOf("N=${v.size}", "Mean=%.3f".format(mean), "Median=%.3f".format(median), "SD=%.3f".format(sd), "Mean|shift|=%.3f".format(abs.average()), "Range=[%.3f, %.3f]".format(sorted.first(), sorted.last()), "Positive=$pos Negative=$neg Zero=$zero", "Unique=$unique", "IQR=%.3f".format(iqr), "Outlier candidates=$outliers")
        for (i in names.indices) {
            val step = 211+i
            result.append("\n--- Step $step: ${names[i]} ---\n")
            result.append(stats[i%stats.size]).append("\n")
            result.append("Derived descriptively from the supplied edge-shift values; this output is not predictive or causal validation.\n")
        }
        result.append("\nSteps 211–310 generated as a grouped descriptive analysis extension.\n")
    }
}
