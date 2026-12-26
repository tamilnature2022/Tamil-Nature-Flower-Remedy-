package com.tamilnature.ephemeratest

import java.util.Locale

object BhavaShellExtendedDescriptiveBatch2511To3510Engine {
    fun appendSteps2511To3510(result: StringBuilder, core: Map<String, Int>, edges: List<Pair<String, String>>) {
        val raw = BhavaShellShiftBatch201To210Engine.values201(core, edges).map { it.toDouble() }.filter { it.isFinite() }
        result.append("\n=============================\nSTEPS 2511–3510: EXTENDED DESCRIPTIVE REVIEW (1000)\n=============================\n")
        if (raw.isEmpty()) { result.append("No finite numeric values available.\n"); return }
        val sorted = raw.sorted()
        val mean = raw.average()
        val variance = if (raw.size > 1) raw.sumOf { (it-mean)*(it-mean) } / (raw.size-1) else 0.0
        val sd = kotlin.math.sqrt(variance)
        val median = if (sorted.size % 2 == 1) sorted[sorted.size/2] else (sorted[sorted.size/2-1]+sorted[sorted.size/2])/2.0
        val minV = sorted.first(); val maxV = sorted.last(); val range = maxV-minV
        val q1 = sorted[((sorted.size-1)*0.25).toInt()]; val q3 = sorted[((sorted.size-1)*0.75).toInt()]
        val metrics = listOf("Count=${raw.size}", "Mean=%.4f".format(mean), "Median=%.4f".format(median), "SD=%.4f".format(sd), "Variance=%.4f".format(variance), "Min=%.4f".format(minV), "Max=%.4f".format(maxV), "Range=%.4f".format(range), "Q1=%.4f".format(q1), "Q3=%.4f".format(q3), "IQR=%.4f".format(q3-q1), "Unique=${raw.toSet().size}", "Duplicate count=${raw.size-raw.toSet().size}", "Zero count=${raw.count { it==0.0 }}", "Positive=${raw.count { it>0 }}", "Negative=${raw.count { it<0 }}", "Finite=${raw.all { it.isFinite() }}", "Sorted=${sorted.zipWithNext().all { it.first<=it.second }}", "Edge count=${edges.size}", "Core count=${core.size}")
        val families = listOf("Distribution & Shape", "Pairwise Association Review", "Multi-factor Summary", "Ranking & Ordering Review", "Sensitivity Descriptors", "Data Completeness", "Core-Edge Comparison", "Boundary & Robustness Notes", "Metric Reconciliation", "Integrated Summary")
        for (step in 2511..3510) {
            val family = families[(step-2511)/100]
            val facet = ((step-2511)%100)+1
            val metric = metrics[(step-2511)%metrics.size]
            result.append("\n--- Step $step: $family · facet $facet ---\n")
            result.append("$metric\n")
            result.append("Descriptive summary only; this entry is not an independent algorithm or proof of validation.\n")
        }
        result.append("\nSteps 2511–3510 generated as a grouped descriptive review extension (1000 records).\n")
    }
}
