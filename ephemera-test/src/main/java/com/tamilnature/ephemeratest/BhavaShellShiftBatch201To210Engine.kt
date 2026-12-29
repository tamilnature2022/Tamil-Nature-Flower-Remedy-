package com.tamilnature.ephemeratest

import java.util.Locale

object BhavaShellShiftBatch201To210Engine {
fun appendSteps201To210(result: StringBuilder, core: Map<String, Int>, edges: List<Pair<String, String>>) {
        appendStep201StandardizedShift(result, core, edges)
        appendStep202SignConsistency(result, core, edges)
        appendStep203ShiftQuantiles(result, core, edges)
        appendStep204ThresholdRates(result, core, edges)
        appendStep205RankProfile(result, core, edges)
        appendStep206NormalizedMagnitude(result, core, edges)
        appendStep207CumulativeShift(result, core, edges)
        appendStep208ShiftFrequency(result, core, edges)
        appendStep209DirectionalBalance(result, core, edges)
        appendStep210SummaryDashboard(result, core, edges)
    }

fun appendStep201StandardizedShift(result: StringBuilder, core: Map<String, Int>, edges: List<Pair<String,String>>) {
        result.append("\n--- Step 201: Standardized Shift Profile ---\n")
        val v=values201(core,edges); if(v.size<2){result.append("Insufficient observations.\n");return}
        val m=v.average(); val sd=kotlin.math.sqrt(v.sumOf{(it-m)*(it-m)}/(v.size-1))
        if(sd==0.0){result.append("Shift values are constant; standardized scores unavailable.\n");return}
        result.append("Mean: %.3f | SD: %.3f\n".format(m,sd))
        result.append("Standardized shifts are expressed relative to this sample's mean and SD; descriptive only.\n")
    }

fun appendStep202SignConsistency(result: StringBuilder, core: Map<String,Int>, edges: List<Pair<String,String>>) {
        result.append("\n--- Step 202: Direction Consistency ---\n")
        val v=values201(core,edges); if(v.isEmpty()){result.append("No valid observations.\n");return}
        val pos=v.count{it>0}; val neg=v.count{it<0}; val zero=v.count{it==0.0}; val n=v.size
        result.append("Dominant direction: %s\nDirection consistency (nonzero): %.1f%%\n".format(if(pos>neg) "Positive" else if(neg>pos) "Negative" else "Balanced",100.0*maxOf(pos,neg)/(pos+neg).coerceAtLeast(1)))
        result.append("Positive: %d | Negative: %d | Zero: %d\n".format(pos,neg,zero))
    }

fun appendStep203ShiftQuantiles(result: StringBuilder, core: Map<String,Int>, edges: List<Pair<String,String>>) {
        result.append("\n--- Step 203: Shift Quantiles ---\n")
        val v=values201(core,edges).sorted(); if(v.isEmpty()){result.append("No valid observations.\n");return}
        fun q(p:Double):Double { val i=((v.size-1)*p).toInt().coerceIn(0,v.size-1); return v[i] }
        result.append("Q1: %.3f | Median: %.3f | Q3: %.3f\n".format(q(.25),q(.5),q(.75)))
        result.append("Quantiles use a simple sorted-index estimate.\n")
    }

fun appendStep204ThresholdRates(result: StringBuilder, core: Map<String,Int>, edges: List<Pair<String,String>>) {
        result.append("\n--- Step 204: Threshold Exceedance Rates ---\n")
        val v=values201(core,edges); if(v.isEmpty()){result.append("No valid observations.\n");return}
        for(t in listOf(1.0,2.0,3.0)) result.append("|Shift| >= %.0f: %.1f%%\n".format(t,100.0*v.count{kotlin.math.abs(it)>=t}/v.size))
        result.append("Threshold rates depend on the selected scale and are descriptive.\n")
    }

fun appendStep205RankProfile(result: StringBuilder, core: Map<String,Int>, edges: List<Pair<String,String>>) {
        result.append("\n--- Step 205: Ranked Shift Magnitudes ---\n")
        val v=values201(core,edges).map{kotlin.math.abs(it)}.sortedDescending(); if(v.isEmpty()){result.append("No valid observations.\n");return}
        result.append("Largest absolute shift: %.3f\nSmallest absolute shift: %.3f\n".format(v.first(),v.last()))
        result.append("Top-5 magnitudes: %s\n".format(v.take(5).joinToString(", "){"%.3f".format(it)}))
    }

fun appendStep206NormalizedMagnitude(result: StringBuilder, core: Map<String,Int>, edges: List<Pair<String,String>>) {
        result.append("\n--- Step 206: Normalized Absolute Magnitude ---\n")
        val v=values201(core,edges).map{kotlin.math.abs(it)}; if(v.isEmpty()){result.append("No valid observations.\n");return}
        val maxv=v.maxOrNull()!!; result.append("Maximum absolute shift: %.3f\n".format(maxv))
        result.append("Mean absolute shift / maximum: %.3f\n".format(if(maxv==0.0)0.0 else v.average()/maxv))
    }

fun appendStep207CumulativeShift(result: StringBuilder, core: Map<String,Int>, edges: List<Pair<String,String>>) {
        result.append("\n--- Step 207: Cumulative Shift Summary ---\n")
        val v=values201(core,edges); if(v.isEmpty()){result.append("No valid observations.\n");return}
        result.append("Sum of shifts: %.3f\n".format(v.sum()))
        result.append("Mean cumulative contribution per edge: %.3f\n".format(v.sum()/v.size))
        result.append("This is a dataset aggregate, not a temporal trajectory.\n")
    }

fun appendStep208ShiftFrequency(result: StringBuilder, core: Map<String,Int>, edges: List<Pair<String,String>>) {
        result.append("\n--- Step 208: Shift Value Frequency ---\n")
        val v=values201(core,edges); if(v.isEmpty()){result.append("No valid observations.\n");return}
        val counts=v.groupingBy{it}.eachCount().toList().sortedByDescending{it.second}.take(10)
        counts.forEach{(value,count)->result.append("%+.0f : %d (%.1f%%)\n".format(value,count,100.0*count/v.size))}
    }

fun appendStep209DirectionalBalance(result: StringBuilder, core: Map<String,Int>, edges: List<Pair<String,String>>) {
        result.append("\n--- Step 209: Directional Balance Index ---\n")
        val v=values201(core,edges); if(v.isEmpty()){result.append("No valid observations.\n");return}
        val p=v.count{it>0}; val n=v.count{it<0}; val z=v.count{it==0.0}; val non=(p+n).coerceAtLeast(1)
        val index=(p-n).toDouble()/non
        result.append("Balance index (-1 to +1): %.3f\nPositive=%d Negative=%d Zero=%d\n".format(index,p,n,z))
        result.append("Index is a descriptive sign-balance measure.\n")
    }

fun appendStep210SummaryDashboard(result: StringBuilder, core: Map<String,Int>, edges: List<Pair<String,String>>) {
        result.append("\n=============================\nSTEP 210 - SHIFT ANALYSIS DASHBOARD\n=============================\n")
        val v=values201(core,edges); if(v.isEmpty()){result.append("No valid observations.\n");return}
        val sorted=v.sorted(); val mean=v.average(); val med=if(sorted.size%2==1)sorted[sorted.size/2] else (sorted[sorted.size/2-1]+sorted[sorted.size/2])/2
        val sd=if(v.size>1) kotlin.math.sqrt(v.sumOf{(it-mean)*(it-mean)}/(v.size-1)) else 0.0
        result.append("N: %d\nMean: %.3f\nMedian: %.3f\nSD: %.3f\nMean |shift|: %.3f\nPositive: %.1f%%\nNegative: %.1f%%\nZero: %.1f%%\n".format(v.size,mean,med,sd,v.map{kotlin.math.abs(it)}.average(),100.0*v.count{it>0}/v.size,100.0*v.count{it<0}/v.size,100.0*v.count{it==0.0}/v.size))
        result.append("Dashboard summarizes the supplied data only; it does not establish prediction, causality, or scientific validation.\n")
    }

fun values201(core: Map<String, Int>, edges: List<Pair<String, String>>): List<Double> =
        edges.mapNotNull { (a,b) -> val x=core[a]; val y=core[b]; if(x!=null && y!=null) (y-x).toDouble() else null }

}
