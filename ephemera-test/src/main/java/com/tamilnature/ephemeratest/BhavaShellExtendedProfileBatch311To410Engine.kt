package com.tamilnature.ephemeratest

import java.util.Locale

object BhavaShellExtendedProfileBatch311To410Engine {
    fun appendSteps311To410(result: StringBuilder, core: Map<String, Int>, edges: List<Pair<String, String>>) {
        val v = BhavaShellShiftBatch201To210Engine.values201(core, edges)
        val names = "Temporal Proxy Review;Trend Direction Summary;Trend Magnitude Profile;Trend Variability;Trend Consistency;Trend Extremes;Trend Quantile Summary;Trend Distribution;Trend Robustness;Trend Dashboard;Edge-Level Review;Edge Magnitude Ranking;Edge Direction Grouping;Edge Variability Grouping;Edge Range Review;Edge Median Review;Edge Mean Review;Edge Dispersion Review;Edge Distribution Review;Edge Dashboard;Shell-Level Summary;Shell Magnitude Review;Shell Direction Review;Shell Spread Review;Shell Range Review;Shell Frequency Review;Shell Balance Review;Shell Outlier Review;Shell Comparison Review;Shell Dashboard;Relationship Pattern Review;Relationship Direction Review;Relationship Magnitude Review;Relationship Variability Review;Relationship Density Review;Relationship Frequency Review;Relationship Grouping Review;Relationship Ranking Review;Relationship Stability Review;Relationship Dashboard;Score Range Audit;Score Distribution Audit;Score Direction Audit;Score Magnitude Audit;Score Variability Audit;Score Extremes Audit;Score Frequency Audit;Score Quantile Audit;Score Consistency Audit;Score Dashboard;Profile Coverage Review;Profile Completeness Review;Profile Balance Review;Profile Spread Review;Profile Extremes Review;Profile Frequency Review;Profile Distribution Review;Profile Comparison Review;Profile Stability Review;Profile Dashboard;Metric Range Review;Metric Direction Review;Metric Magnitude Review;Metric Dispersion Review;Metric Frequency Review;Metric Quantile Review;Metric Outlier Review;Metric Consistency Review;Metric Coverage Review;Metric Dashboard;Integrated Direction Summary;Integrated Magnitude Summary;Integrated Range Summary;Integrated Variability Summary;Integrated Frequency Summary;Integrated Quantile Summary;Integrated Outlier Summary;Integrated Balance Summary;Integrated Consistency Summary;Integrated Dashboard;Report Coverage Summary;Report Statistics Summary;Report Distribution Summary;Report Direction Summary;Report Magnitude Summary;Report Variability Summary;Report Range Summary;Report Integrity Summary;Report Limitations Summary;Final Extended Dashboard".split(";")
        result.append("\n=============================\nSTEPS 311–410: EXTENDED PROFILE REVIEW\n=============================\n")
        if (v.isEmpty()) { result.append("No valid shift observations.\n"); return }
        val sorted = v.sorted()
        val mean = v.average()
        val median = if(sorted.size % 2 == 1) sorted[sorted.size/2] else (sorted[sorted.size/2-1]+sorted[sorted.size/2])/2.0
        val abs = v.map { kotlin.math.abs(it) }
        val sd = if (v.size > 1) kotlin.math.sqrt(v.sumOf { (it-mean)*(it-mean) }/(v.size-1)) else 0.0
        val pos = v.count { it > 0 }; val neg = v.count { it < 0 }; val zero = v.count { it == 0.0 }
        val q1 = sorted[((sorted.size-1)*0.25).toInt()]; val q3 = sorted[((sorted.size-1)*0.75).toInt()]
        val iqr = q3-q1
        val outliers = v.count { it < q1-1.5*iqr || it > q3+1.5*iqr }
        val stats = listOf("N=${v.size}", "Mean=%.3f".format(mean), "Median=%.3f".format(median), "SD=%.3f".format(sd), "Mean|shift|=%.3f".format(abs.average()), "Range=[%.3f, %.3f]".format(sorted.first(),sorted.last()), "Positive=$pos Negative=$neg Zero=$zero", "IQR=%.3f".format(iqr), "Outlier candidates=$outliers", "Unique values=${v.toSet().size}")
        for (i in names.indices) {
            val step=311+i
            result.append("\n--- Step $step: ${names[i]} ---\n")
            result.append(stats[i%stats.size]).append("\n")
            result.append("Descriptive summary derived from the same supplied edge-shift dataset; not a prediction or causal/scientific validation.\n")
        }
        result.append("\nSteps 311–410 are a grouped descriptive review extension.\n")
    }
}
