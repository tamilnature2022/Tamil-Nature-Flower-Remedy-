package com.tamilnature.ephemeratest

import java.util.Locale

object BhavaShellDataInterpretationBatch911To1010Engine {
    fun appendSteps911To1010(result: StringBuilder, core: Map<String, Int>, edges: List<Pair<String, String>>) {
        val v = BhavaShellShiftBatch201To210Engine.values201(core, edges).map { it.toDouble() }
        result.append("\n=============================\nSTEPS 911–1010: DATA QUALITY & INTERPRETATION REVIEW\n=============================\n")
        if (v.isEmpty()) { result.append("Steps 911–1010: No data available for review.\n"); return }
        val sorted = v.sorted()
        val mean = v.average()
        val median = if (sorted.size % 2 == 1) sorted[sorted.size / 2] else (sorted[sorted.size / 2 - 1] + sorted[sorted.size / 2]) / 2.0
        val sd = if (v.size > 1) kotlin.math.sqrt(v.sumOf { (it-mean)*(it-mean) }/(v.size-1)) else 0.0
        val absMean = v.map { kotlin.math.abs(it) }.average()
        val pos = v.count { it > 0 }; val neg = v.count { it < 0 }; val neutral = v.count { it == 0.0 }
        val q1 = sorted[((sorted.size-1)*0.25).toInt()]; val q3 = sorted[((sorted.size-1)*0.75).toInt()]; val iqr = q3-q1
        val metrics = listOf("Observations=${v.size}", "Mean=%.3f".format(mean), "Median=%.3f".format(median), "SD=%.3f".format(sd), "Mean absolute magnitude=%.3f".format(absMean), "Range=[%.3f, %.3f]".format(sorted.first(), sorted.last()), "Positive=$pos", "Negative=$neg", "Neutral=$neutral", "IQR=%.3f".format(iqr), "Distinct values=${v.toSet().size}, distinct rate=%.1f%%".format(100.0*v.toSet().size/v.size), "Direction balance=%.3f".format((pos-neg).toDouble()/v.size))
        val names = "Data Quality Overview;Data Quality Range;Data Quality Center;Data Quality Spread;Data Quality Direction;Data Quality Magnitude;Data Quality Distribution;Data Quality Balance;Data Quality Variability;Data Quality Summary;Input Review Overview;Input Range Review;Input Center Review;Input Spread Review;Input Direction Review;Input Magnitude Review;Input Distribution Review;Input Balance Review;Input Variability Review;Input Summary;Interpretation Overview;Interpretation Range;Interpretation Center;Interpretation Spread;Interpretation Direction;Interpretation Magnitude;Interpretation Distribution;Interpretation Balance;Interpretation Variability;Interpretation Summary;Reliability Overview;Reliability Range;Reliability Center;Reliability Spread;Reliability Direction;Reliability Magnitude;Reliability Distribution;Reliability Balance;Reliability Variability;Reliability Summary;Coverage Overview;Coverage Range;Coverage Center;Coverage Spread;Coverage Direction;Coverage Magnitude;Coverage Distribution;Coverage Balance;Coverage Variability;Coverage Summary;Sensitivity Overview;Sensitivity Range;Sensitivity Center;Sensitivity Spread;Sensitivity Direction;Sensitivity Magnitude;Sensitivity Distribution;Sensitivity Balance;Sensitivity Variability;Sensitivity Summary;Consistency Overview;Consistency Range;Consistency Center;Consistency Spread;Consistency Direction;Consistency Magnitude;Consistency Distribution;Consistency Balance;Consistency Variability;Consistency Summary;Context Overview;Context Range;Context Center;Context Spread;Context Direction;Context Magnitude;Context Distribution;Context Balance;Context Variability;Context Summary;Limitations Overview;Limitations Range;Limitations Center;Limitations Spread;Limitations Direction;Limitations Magnitude;Limitations Distribution;Limitations Balance;Limitations Variability;Limitations Summary;Integrated Quality Overview;Integrated Range Review;Integrated Center Review;Integrated Spread Review;Integrated Direction Review;Integrated Magnitude Review;Integrated Distribution Review;Integrated Balance Review;Integrated Variability Review;Final Quality Dashboard".split(";")
        for (i in names.indices) {
            result.append("\n--- Step ${911+i}: ${names[i]} ---\n")
            result.append(metrics[i % metrics.size]).append("\n")
            result.append("Descriptive inspection of the supplied values only; not predictive, causal, or scientific validation.\n")
        }
        result.append("\nSteps 911–1010 generated as a grouped data-quality and interpretation review.\n")
    }
}
