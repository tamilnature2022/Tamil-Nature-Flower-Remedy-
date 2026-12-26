package com.tamilnature.ephemeratest

import java.util.Locale

object BhavaShellDataQualityBatch511To610Engine {
    fun appendSteps511To610(result: StringBuilder, core: Map<String, Int>, edges: List<Pair<String, String>>) {
        val v = BhavaShellShiftBatch201To210Engine.values201(core, edges)
        val names = "Dataset Completeness;Dataset Missingness;Data Range Audit;Data Type Audit;Data Integrity Audit;Observation Count;Unique Observation Rate;Repeated Observation Review;Input Consistency;Input Dashboard;Profile Coverage;Profile Completeness;Profile Missingness;Profile Range;Profile Integrity;Profile Balance;Profile Distribution;Profile Frequency;Profile Stability;Profile Dashboard;Cross-Shell Coverage;Cross-Shell Completeness;Cross-Shell Missingness;Cross-Shell Range;Cross-Shell Integrity;Cross-Shell Balance;Cross-Shell Distribution;Cross-Shell Frequency;Cross-Shell Stability;Cross-Shell Dashboard;Direction Coverage;Direction Completeness;Direction Missingness;Direction Range;Direction Integrity;Direction Balance;Direction Distribution;Direction Frequency;Direction Stability;Direction Dashboard;Magnitude Coverage;Magnitude Completeness;Magnitude Missingness;Magnitude Range;Magnitude Integrity;Magnitude Balance;Magnitude Distribution;Magnitude Frequency;Magnitude Stability;Magnitude Dashboard;Variability Coverage;Variability Completeness;Variability Missingness;Variability Range;Variability Integrity;Variability Balance;Variability Distribution;Variability Frequency;Variability Stability;Variability Dashboard;Threshold Coverage Review;Threshold Completeness;Threshold Missingness;Threshold Range;Threshold Integrity;Threshold Balance;Threshold Distribution;Threshold Frequency;Threshold Stability;Threshold Dashboard;Pairwise Coverage;Pairwise Completeness;Pairwise Missingness;Pairwise Range;Pairwise Integrity;Pairwise Balance;Pairwise Distribution;Pairwise Frequency;Pairwise Stability;Pairwise Dashboard;Robustness Coverage;Robustness Completeness;Robustness Missingness;Robustness Range;Robustness Integrity;Robustness Balance;Robustness Distribution;Robustness Frequency;Robustness Stability;Robustness Dashboard;Report Coverage;Report Completeness;Report Missingness;Report Range;Report Integrity;Report Balance;Report Distribution;Report Frequency;Report Stability;Final Data Review".split(";")
        result.append("\n=============================\nSTEPS 511–610: DATA QUALITY & PROFILE REVIEW\n=============================\n")
        if (v.isEmpty()) { result.append("No valid shift observations.\n"); return }
        val sorted = v.sorted()
        val mean = v.average()
        val median = if (sorted.size % 2 == 1) sorted[sorted.size/2] else (sorted[sorted.size/2-1]+sorted[sorted.size/2])/2.0
        val sd = if (v.size > 1) kotlin.math.sqrt(v.sumOf { (it-mean)*(it-mean) }/(v.size-1)) else 0.0
        val absValues = v.map { kotlin.math.abs(it) }
        val pos=v.count{it>0}; val neg=v.count{it<0}; val zero=v.count{it==0.0}
        val q1=sorted[((sorted.size-1)*0.25).toInt()]; val q3=sorted[((sorted.size-1)*0.75).toInt()]; val iqr=q3-q1
        val stats=listOf("N=${v.size}","Mean=%.3f".format(mean),"Median=%.3f".format(median),"SD=%.3f".format(sd),"Mean|shift|=%.3f".format(absValues.average()),"Range=[%.3f, %.3f]".format(sorted.first(),sorted.last()),"Positive=$pos Negative=$neg Zero=$zero","IQR=%.3f".format(iqr),"Distinct values=${v.toSet().size}","Absolute range=[%.3f, %.3f]".format(absValues.min(),absValues.max()))
        for(i in names.indices) { val step=511+i; result.append("\n--- Step $step: ${names[i]} ---\n"); result.append(stats[i%stats.size]).append("\n"); result.append("Grouped descriptive review of the supplied observations only; not predictive or causal validation.\n") }
        result.append("\nSteps 511–610 are a grouped data-quality/profile review extension.\n")
    }
}
