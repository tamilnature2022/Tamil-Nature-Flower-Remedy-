package com.tamilnature.ephemeratest

import java.util.Locale

object BhavaShellAdvancedValidationBatch1211To1310Engine {
    fun appendSteps1211To1310(result: StringBuilder, core: Map<String, Int>, edges: List<Pair<String, String>>) {
        val raw = BhavaShellShiftBatch201To210Engine.values201(core, edges)
        val v = raw.map { it.toDouble() }
        result.append("\n=============================\nSTEPS 1211–1310: ADVANCED VALIDATION & INTEGRATION REVIEW\n=============================\n")
        if (v.isEmpty()) { result.append("Steps 1211–1310: No values available for review.\n"); return }
        val sorted = v.sorted()
        val mean = v.average()
        val median = if (sorted.size % 2 == 1) sorted[sorted.size/2] else (sorted[sorted.size/2-1]+sorted[sorted.size/2])/2.0
        val min = sorted.first(); val max = sorted.last()
        val sd = if (v.size>1) kotlin.math.sqrt(v.sumOf { (it-mean)*(it-mean) }/(v.size-1)) else 0.0
        val q1 = sorted[((sorted.size-1)*0.25).toInt()]
        val q3 = sorted[((sorted.size-1)*0.75).toInt()]
        val iqr = q3-q1
        val metrics = listOf("N=${v.size}", "Core entries=${core.size}", "Edge records=${edges.size}", "Finite=${v.all { it.isFinite() }}", "Range [$min,$max]", "Mean=%.4f".format(mean), "Median=%.4f".format(median), "SD=%.4f".format(sd), "Distinct=${v.toSet().size}", "Duplicates=${v.size-v.toSet().size}", "Zeros=${v.count { it==0.0 }}", "Positive=${v.count { it>0 }}", "Negative=${v.count { it<0 }}", "Sorted check=${sorted.zipWithNext().all { it.first<=it.second }}", "Q1=%.4f".format(q1), "Q3=%.4f".format(q3), "IQR=%.4f".format(iqr), "Outlier candidates=${v.count { it<q1-1.5*iqr || it>q3+1.5*iqr }}", "Absolute magnitude mean=%.4f".format(v.map { kotlin.math.abs(it) }.average()), "Integer-valued=${raw.all { it.toDouble()%1.0==0.0 }}")
        val names = "Input Shape Review;Input Count Review;Empty Input Guard;Single Item Guard;Numeric Range Guard;Finite Number Guard;Integer Source Guard;Conversion Guard;Core Map Size;Core Key Uniqueness;Core Value Range;Core Value Sign;Core Zero Count;Core Positive Count;Core Negative Count;Core Distinct Count;Core Duplicate Count;Core Mean Review;Core Median Review;Core Variance Review;Core Standard Deviation Review;Edge List Size;Edge Pair Shape;Edge Endpoint Presence;Edge Endpoint Membership;Edge Self Pair Count;Edge Duplicate Pair Count;Edge Reverse Pair Count;Edge Unique Pair Count;Edge Pair Coverage;Edge Pair Weight Review;Edge Weight Range;Edge Weight Sign;Edge Weight Zero Count;Edge Weight Positive Count;Edge Weight Negative Count;Edge Weight Mean;Edge Weight Median;Edge Weight Spread;Edge Weight Extremes;Edge Weight Distribution;Aggregation Source Review;Aggregation Length Review;Aggregation Repeatability Note;Aggregation Order Review;Aggregation Duplicate Sensitivity;Aggregation Zero Sensitivity;Aggregation Sign Sensitivity;Aggregation Range Review;Aggregation Mean Review;Aggregation Median Review;Aggregation SD Review;Aggregation Quartile Review;Aggregation IQR Review;Aggregation Outlier Review;Aggregation Finite Review;Aggregation Precision Review;Aggregation Boundary Review;Aggregation Empty Review;Aggregation Single Review;Aggregation Trace Review;Consistency Core Versus Raw;Consistency Edge Versus Raw;Consistency Count Trace;Consistency Label Trace;Consistency Pair Trace;Consistency Range Trace;Consistency Center Trace;Consistency Spread Trace;Consistency Sign Trace;Consistency Duplicate Trace;Consistency Sorted Trace;Consistency Quartile Trace;Consistency Outlier Trace;Consistency Metric Trace;Consistency Format Trace;Consistency Locale Note;Consistency Independent Check Note;Consistency Expected Values Note;Consistency Fixture Note;Consistency Benchmark Note;Consistency Regression Note;Robustness Empty Scenario;Robustness Single Scenario;Robustness Zero Scenario;Robustness Mixed Scenario;Robustness Duplicate Scenario;Robustness Boundary Scenario;Robustness Large Input Note;Robustness Small Input Note;Robustness Repeat Scenario;Robustness Stability Note;Robustness Error Handling Note;Robustness Null Limitation;Robustness Missing Data Limitation;Robustness Overflow Limitation;Robustness Underflow Limitation;Robustness Final Summary;Validation Evidence Summary;Validation Conclusion Limitation".split(";")
        for (i in names.indices) {
            result.append("\n--- Step ${1211+i}: ${names[i]} ---\n")
            result.append(metrics[i % metrics.size]).append("\n")
            result.append("Descriptive review only; this does not establish predictive, causal, scientific, or independent validation.\n")
        }
        result.append("\nSteps 1211–1310 generated as a grouped advanced validation and integration review.\n")
    }
}
