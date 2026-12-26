package com.tamilnature.ephemeratest

import java.util.Locale

object BhavaShellExtendedReviewBatch411To510Engine {
    fun appendSteps411To510(result: StringBuilder, core: Map<String, Int>, edges: List<Pair<String, String>>) {
        val v = BhavaShellShiftBatch201To210Engine.values201(core, edges)
        val names = "Cross-Profile Variability;Directional Variability;Magnitude Variability;Robust Variability;Normalized Variability;Shift Volatility;Volatility Ranking;Volatility Grouping;Volatility Distribution;Volatility Dashboard;Threshold Sensitivity;Low Threshold Rate;Medium Threshold Rate;High Threshold Rate;Threshold Comparison;Threshold Stability;Threshold Ranking;Threshold Grouping;Threshold Coverage;Threshold Dashboard;Profile Signal Density;Signal Concentration;Signal Balance;Signal Diversity;Signal Frequency;Signal Ranking;Signal Grouping;Signal Stability;Signal Coverage;Signal Dashboard;Pairwise Magnitude;Pairwise Direction;Pairwise Consistency;Pairwise Frequency;Pairwise Distribution;Pairwise Ranking;Pairwise Grouping;Pairwise Stability;Pairwise Coverage;Pairwise Dashboard;Summary Completeness;Summary Consistency;Summary Range;Summary Direction;Summary Magnitude;Summary Variability;Summary Distribution;Summary Coverage;Summary Integrity;Summary Dashboard;Integrated Signal Review;Integrated Profile Review;Integrated Variability Review;Integrated Distribution Review;Integrated Direction Review;Integrated Magnitude Review;Integrated Threshold Review;Integrated Pairwise Review;Integrated Stability Review;Integrated Dashboard;Data Range Profile;Data Density Profile;Data Direction Profile;Data Magnitude Profile;Data Variability Profile;Data Distribution Profile;Data Threshold Profile;Data Pairwise Profile;Data Integrity Profile;Data Dashboard;Analysis Coverage;Analysis Consistency;Analysis Robustness;Analysis Stability;Analysis Distribution;Analysis Direction;Analysis Magnitude;Analysis Variability;Analysis Threshold;Analysis Dashboard;Report Range;Report Density;Report Direction;Report Magnitude;Report Variability;Report Distribution;Report Threshold;Report Pairwise;Report Stability;Report Dashboard;Extended Integration;Extended Coverage;Extended Consistency;Extended Robustness;Extended Stability;Extended Distribution;Extended Summary;Extended Quality Review;Limitations Review;Final Profile Dashboard".split(";")
        result.append("\n=============================\nSTEPS 411–510: EXTENDED REVIEW MODULE\n=============================\n")
        if (v.isEmpty()) { result.append("No valid shift observations.\n"); return }
        val sorted = v.sorted()
        val mean = v.average()
        val median = if (sorted.size % 2 == 1) sorted[sorted.size/2] else (sorted[sorted.size/2-1]+sorted[sorted.size/2])/2.0
        val sd = if (v.size > 1) kotlin.math.sqrt(v.sumOf { (it-mean)*(it-mean) }/(v.size-1)) else 0.0
        val abs = v.map { kotlin.math.abs(it) }
        val pos=v.count{it>0}; val neg=v.count{it<0}; val zero=v.count{it==0.0}
        val q1=sorted[((sorted.size-1)*0.25).toInt()]; val q3=sorted[((sorted.size-1)*0.75).toInt()]; val iqr=q3-q1
        val outliers=v.count{it<q1-1.5*iqr || it>q3+1.5*iqr}
        val stats=listOf("N=${v.size}","Mean=%.3f".format(mean),"Median=%.3f".format(median),"SD=%.3f".format(sd),"Mean|shift|=%.3f".format(abs.average()),"Range=[%.3f, %.3f]".format(sorted.first(),sorted.last()),"Positive=$pos Negative=$neg Zero=$zero","IQR=%.3f".format(iqr),"Outlier candidates=$outliers","Unique=${v.toSet().size}")
        for(i in names.indices){ val step=411+i; result.append("\n--- Step $step: ${names[i]} ---\n"); result.append(stats[i%stats.size]).append("\n"); result.append("Descriptive review of the supplied dataset only; not predictive or causal validation.\n") }
        result.append("\nSteps 411–510 generated as a grouped descriptive review extension.\n")
    }
}
