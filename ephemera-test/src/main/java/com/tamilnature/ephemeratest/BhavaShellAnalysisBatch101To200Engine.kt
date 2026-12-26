package com.tamilnature.ephemeratest

import java.util.Locale
import kotlin.math.roundToInt

object BhavaShellAnalysisBatch101To200Engine {
fun appendStep101Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 101 - SHELL GAP FREQUENCY LEAVE-ONE-LINK-OUT SENSITIVITY\n")
        result.append("=============================\n\n")

        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        if (gaps.size < 2) {
            result.append("At least two cross-shell links are required for leave-one-link-out sensitivity.\n")
            result.append("Sensitivity metrics unavailable for this dataset.\n")
            result.append("Statistics are descriptive only, not causal or predictive.\n")
            return
        }

        fun normalizedEntropy(values: List<Int>): Double {
            if (values.isEmpty()) return 0.0
            val f = values.groupingBy { it }.eachCount()
            if (f.size <= 1) return 0.0
            val n = values.size.toDouble()
            val h = -f.values.map { it / n }.sumOf { p -> p * kotlin.math.ln(p) }
            return h / kotlin.math.ln(f.size.toDouble())
        }

        val baselineEntropy = normalizedEntropy(gaps)
        val baselineTopShare = gaps.groupingBy { it }.eachCount().values.maxOrNull()?.toDouble()?.div(gaps.size) ?: 0.0
        val entropyChanges = gaps.indices.map { index ->
            normalizedEntropy(gaps.filterIndexed { i, _ -> i != index }) - baselineEntropy
        }
        val topShareChanges = gaps.indices.map { index ->
            val remaining = gaps.filterIndexed { i, _ -> i != index }
            val top = remaining.groupingBy { it }.eachCount().values.maxOrNull() ?: 0
            top.toDouble() / remaining.size - baselineTopShare
        }
        result.append("Cross-shell gap link count | ${gaps.size}\n")
        result.append("Baseline normalized gap entropy | %.4f\n".format(baselineEntropy))
        result.append("Baseline dominant-gap share | %.4f\n".format(baselineTopShare))
        result.append("Leave-one-link-out entropy change range | %.4f to %.4f\n".format(entropyChanges.minOrNull() ?: 0.0, entropyChanges.maxOrNull() ?: 0.0))
        result.append("Leave-one-link-out dominant-share change range | %.4f to %.4f\n".format(topShareChanges.minOrNull() ?: 0.0, topShareChanges.maxOrNull() ?: 0.0))
        result.append("Largest absolute entropy change | %.4f\n".format(entropyChanges.maxOfOrNull { kotlin.math.abs(it) } ?: 0.0))
        result.append("Largest absolute dominant-share change | %.4f\n".format(topShareChanges.maxOfOrNull { kotlin.math.abs(it) } ?: 0.0))
        result.append("Interpretation | Indicates how sensitive gap-frequency summaries are to removal of one link.\n")
        result.append("Statistics are descriptive only, not causal or predictive.\n")
    }

fun appendStep102Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 102 - CROSS-SHELL GAP MEAN AND VARIANCE JACKKNIFE PROFILE\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        if (gaps.size < 2) {
            result.append("At least two cross-shell links are required for jackknife analysis.\n")
            result.append("Metrics unavailable for this dataset.\n")
            result.append("Statistics are descriptive only, not causal or predictive.\n")
            return
        }
        val mean = gaps.average()
        val variance = gaps.map { (it - mean) * (it - mean) }.average()
        val jackMeans = gaps.indices.map { i -> gaps.filterIndexed { j, _ -> j != i }.average() }
        val jackVars = gaps.indices.map { i ->
            val remaining = gaps.filterIndexed { j, _ -> j != i }
            val m = remaining.average()
            remaining.map { (it - m) * (it - m) }.average()
        }
        val meanRange = (jackMeans.minOrNull() ?: mean)..(jackMeans.maxOrNull() ?: mean)
        val varianceRange = (jackVars.minOrNull() ?: variance)..(jackVars.maxOrNull() ?: variance)
        val meanJackknifeSE = kotlin.math.sqrt((gaps.size - 1).toDouble() / gaps.size * jackMeans.sumOf { (it - jackMeans.average()) * (it - jackMeans.average()) })
        val varJackknifeSE = kotlin.math.sqrt((gaps.size - 1).toDouble() / gaps.size * jackVars.sumOf { (it - jackVars.average()) * (it - jackVars.average()) })
        result.append("Cross-shell gap link count | ${gaps.size}\n")
        result.append("Baseline mean gap | %.4f\n".format(mean))
        result.append("Baseline population variance | %.4f\n".format(variance))
        result.append("Leave-one-link-out mean range | %.4f to %.4f\n".format(meanRange.start, meanRange.endInclusive))
        result.append("Leave-one-link-out variance range | %.4f to %.4f\n".format(varianceRange.start, varianceRange.endInclusive))
        result.append("Jackknife SE (mean gap) | %.4f\n".format(meanJackknifeSE))
        result.append("Jackknife SE (variance) | %.4f\n".format(varJackknifeSE))
        result.append("Interpretation | Describes the sensitivity of mean and variance summaries to one-link removal.\n")
        result.append("Statistics are descriptive only, not causal or predictive.\n")
    }

fun appendStep103RobustGapDispersion(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 103 - CROSS-SHELL GAP ROBUST DISPERSION PROFILE\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        if (gaps.isEmpty()) {
            result.append("No valid cross-shell gaps available.\n")
            result.append("Robust dispersion metrics unavailable.\n")
            result.append("Statistics are descriptive only, not causal or predictive.\n")
            return
        }
        fun median(values: List<Double>): Double {
            val sorted = values.sorted()
            val n = sorted.size
            return if (n % 2 == 1) sorted[n / 2] else (sorted[n / 2 - 1] + sorted[n / 2]) / 2.0
        }
        val values = gaps.map { it.toDouble() }
        val med = median(values)
        val q1 = median(values.filterIndexed { i, _ -> i < values.size }.sorted().let { sorted ->
            sorted.take(sorted.size / 2)
        })
        val sortedValues = values.sorted()
        val lower = sortedValues.take(sortedValues.size / 2)
        val upper = sortedValues.drop((sortedValues.size + 1) / 2)
        val q1v = if (lower.isNotEmpty()) median(lower) else med
        val q3v = if (upper.isNotEmpty()) median(upper) else med
        val iqr = q3v - q1v
        val mad = median(values.map { kotlin.math.abs(it - med) })
        val robustScale = 1.4826 * mad
        result.append("Valid cross-shell gap count | ${gaps.size}\n")
        result.append("Median gap | %.4f\n".format(med))
        result.append("Q1 | %.4f\n".format(q1v))
        result.append("Q3 | %.4f\n".format(q3v))
        result.append("Interquartile range (IQR) | %.4f\n".format(iqr))
        result.append("Median absolute deviation (MAD) | %.4f\n".format(mad))
        result.append("MAD-based robust scale (1.4826 x MAD) | %.4f\n".format(robustScale))
        result.append("Interpretation | Robust summaries describe gap dispersion with reduced sensitivity to extreme values.\n")
        result.append("Statistics are descriptive only, not causal or predictive.\n")
    }

fun appendStep104RobustDispersionJackknife(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 104 - ROBUST DISPERSION LEAVE-ONE-LINK-OUT SENSITIVITY\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        if (gaps.size < 3) {
            result.append("At least three valid cross-shell links are required.\n")
            result.append("Robust jackknife sensitivity metrics unavailable.\n")
            result.append("Statistics are descriptive only, not causal or predictive.\n")
            return
        }
        fun median(values: List<Double>): Double {
            val sorted = values.sorted()
            val n = sorted.size
            return if (n % 2 == 1) sorted[n / 2] else (sorted[n / 2 - 1] + sorted[n / 2]) / 2.0
        }
        fun robustMetrics(g: List<Int>): List<Double> {
            val v = g.map { it.toDouble() }
            val med = median(v)
            val sorted = v.sorted()
            val lower = sorted.take(sorted.size / 2)
            val upper = sorted.drop((sorted.size + 1) / 2)
            val q1 = if (lower.isNotEmpty()) median(lower) else med
            val q3 = if (upper.isNotEmpty()) median(upper) else med
            val iqr = q3 - q1
            val mad = median(v.map { kotlin.math.abs(it - med) })
            return listOf(med, iqr, mad, 1.4826 * mad)
        }
        val baseline = robustMetrics(gaps)
        val jack = gaps.indices.map { i -> robustMetrics(gaps.filterIndexed { j, _ -> j != i }) }
        val labels = listOf("Median", "IQR", "MAD", "MAD-based robust scale")
        result.append("Valid cross-shell gap link count | ${gaps.size}\n")
        labels.forEachIndexed { index, label ->
            val vals = jack.map { it[index] }
            val baselineValue = baseline[index]
            val lo = vals.minOrNull() ?: baselineValue
            val hi = vals.maxOrNull() ?: baselineValue
            val mean = vals.average()
            val se = kotlin.math.sqrt((gaps.size - 1).toDouble() / gaps.size *
                vals.sumOf { (it - mean) * (it - mean) })
            result.append("$label baseline | %.4f\n".format(baselineValue))
            result.append("$label leave-one-link-out range | %.4f to %.4f\n".format(lo, hi))
            result.append("$label jackknife SE | %.4f\n".format(se))
        }
        result.append("Interpretation | Quantifies sensitivity of robust dispersion summaries to removal of one cross-shell link.\n")
        result.append("Statistics are descriptive only, not causal or predictive.\n")
    }

fun appendStep105RobustBootstrapProfile(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 105 - ROBUST DISPERSION BOOTSTRAP CONFIDENCE PROFILE\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        if (gaps.size < 3) {
            result.append("At least three valid cross-shell links are required.\n")
            result.append("Bootstrap confidence profile unavailable.\n")
            result.append("Statistics are descriptive only, not causal or predictive.\n")
            return
        }
        fun median(values: List<Double>): Double {
            val sorted = values.sorted()
            val n = sorted.size
            return if (n % 2 == 1) sorted[n / 2] else (sorted[n / 2 - 1] + sorted[n / 2]) / 2.0
        }
        fun metrics(sample: List<Int>): List<Double> {
            val v = sample.map { it.toDouble() }
            val med = median(v)
            val sorted = v.sorted()
            val lower = sorted.take(sorted.size / 2)
            val upper = sorted.drop((sorted.size + 1) / 2)
            val q1 = if (lower.isNotEmpty()) median(lower) else med
            val q3 = if (upper.isNotEmpty()) median(upper) else med
            val mad = median(v.map { kotlin.math.abs(it - med) })
            return listOf(med, q3 - q1, mad, 1.4826 * mad)
        }
        val bootstrapCount = 1000
        val rng = java.util.Random(105L)
        val bootstrapMetrics = ArrayList<List<Double>>(bootstrapCount)
        repeat(bootstrapCount) {
            val sample = List(gaps.size) { gaps[rng.nextInt(gaps.size)] }
            bootstrapMetrics.add(metrics(sample))
        }
        val labels = listOf("Median", "IQR", "MAD", "MAD-based robust scale")
        val baseline = metrics(gaps)
        result.append("Valid cross-shell gap count | ${gaps.size}\n")
        result.append("Bootstrap resamples | $bootstrapCount\n")
        result.append("Confidence interval | Percentile 95% (2.5th to 97.5th)\n")
        labels.forEachIndexed { index, label ->
            val sorted = bootstrapMetrics.map { it[index] }.sorted()
            val lowIndex = (0.025 * (bootstrapCount - 1)).toInt()
            val highIndex = (0.975 * (bootstrapCount - 1)).toInt()
            result.append("$label observed value | %.4f\n".format(baseline[index]))
            result.append("$label bootstrap 95% interval | %.4f to %.4f\n".format(sorted[lowIndex], sorted[highIndex]))
        }
        result.append("Interpretation | Bootstrap intervals estimate resampling variability in robust gap summaries.\n")
        result.append("Bootstrap resampling is descriptive and does not establish causality or prediction.\n")
    }

fun appendStep106BootstrapIntervalStability(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 106 - BOOTSTRAP INTERVAL STABILITY PROFILE\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        if (gaps.size < 3) {
            result.append("At least three valid cross-shell links are required.\n")
            result.append("Bootstrap interval stability profile unavailable.\n")
            return
        }
        fun median(values: List<Double>): Double {
            val sorted = values.sorted()
            val n = sorted.size
            return if (n % 2 == 1) sorted[n / 2] else (sorted[n / 2 - 1] + sorted[n / 2]) / 2.0
        }
        fun metrics(sample: List<Int>): List<Double> {
            val v = sample.map { it.toDouble() }
            val med = median(v)
            val sorted = v.sorted()
            val lower = sorted.take(sorted.size / 2)
            val upper = sorted.drop((sorted.size + 1) / 2)
            val q1 = if (lower.isNotEmpty()) median(lower) else med
            val q3 = if (upper.isNotEmpty()) median(upper) else med
            val mad = median(v.map { kotlin.math.abs(it - med) })
            return listOf(med, q3 - q1, mad, 1.4826 * mad)
        }
        val labels = listOf("Median", "IQR", "MAD", "MAD-based robust scale")
        val batchCount = 10
        val resamplesPerBatch = 200
        val rng = java.util.Random(106L)
        val batchIntervals = ArrayList<List<Pair<Double, Double>>>()
        repeat(batchCount) {
            val samples = ArrayList<List<Double>>(resamplesPerBatch)
            repeat(resamplesPerBatch) {
                val sample = List(gaps.size) { gaps[rng.nextInt(gaps.size)] }
                samples.add(metrics(sample))
            }
            val intervals = labels.indices.map { index ->
                val sorted = samples.map { it[index] }.sorted()
                val low = sorted[(0.025 * (resamplesPerBatch - 1)).toInt()]
                val high = sorted[(0.975 * (resamplesPerBatch - 1)).toInt()]
                Pair(low, high)
            }
            batchIntervals.add(intervals)
        }
        result.append("Valid cross-shell gap count | ${gaps.size}\n")
        result.append("Bootstrap batches | $batchCount\n")
        result.append("Resamples per batch | $resamplesPerBatch\n")
        result.append("Total resamples | ${batchCount * resamplesPerBatch}\n\n")
        labels.forEachIndexed { index, label ->
            val widths = batchIntervals.map { it[index].second - it[index].first }
            val endpointsLow = batchIntervals.map { it[index].first }
            val endpointsHigh = batchIntervals.map { it[index].second }
            result.append("$label mean interval width across batches | %.4f\n".format(widths.average()))
            result.append("$label interval-width range | %.4f to %.4f\n".format(widths.minOrNull() ?: 0.0, widths.maxOrNull() ?: 0.0))
            result.append("$label lower-bound batch range | %.4f to %.4f\n".format(endpointsLow.minOrNull() ?: 0.0, endpointsLow.maxOrNull() ?: 0.0))
            result.append("$label upper-bound batch range | %.4f to %.4f\n\n".format(endpointsHigh.minOrNull() ?: 0.0, endpointsHigh.maxOrNull() ?: 0.0))
        }
        result.append("Interpretation | Batch-to-batch interval variation is a descriptive check on bootstrap interval stability.\n")
        result.append("This profile does not establish causality or prediction.\n")
    }

fun appendStep107BootstrapDistributionShape(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 107 - BOOTSTRAP DISTRIBUTION SHAPE ANALYSIS\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        if (gaps.size < 3) {
            result.append("At least three valid cross-shell links are required.\n")
            result.append("Bootstrap distribution shape analysis unavailable.\n")
            return
        }
        fun median(values: List<Double>): Double {
            val s = values.sorted()
            return if (s.size % 2 == 1) s[s.size / 2] else (s[s.size / 2 - 1] + s[s.size / 2]) / 2.0
        }
        fun metrics(sample: List<Int>): List<Double> {
            val v = sample.map { it.toDouble() }
            val med = median(v)
            val s = v.sorted()
            val lo = s.take(s.size / 2)
            val hi = s.drop((s.size + 1) / 2)
            val q1 = if (lo.isNotEmpty()) median(lo) else med
            val q3 = if (hi.isNotEmpty()) median(hi) else med
            val mad = median(v.map { kotlin.math.abs(it - med) })
            return listOf(med, q3 - q1, mad, 1.4826 * mad)
        }
        val labels = listOf("Median", "IQR", "MAD", "MAD-based robust scale")
        val rng = java.util.Random(107L)
        val resampleCount = 1000
        val distributions = labels.indices.map { ArrayList<Double>(resampleCount) }
        repeat(resampleCount) {
            val sample = List(gaps.size) { gaps[rng.nextInt(gaps.size)] }
            val values = metrics(sample)
            values.forEachIndexed { i, value -> distributions[i].add(value) }
        }
        result.append("Valid cross-shell gap count | ${gaps.size}\n")
        result.append("Bootstrap resamples | $resampleCount\n\n")
        distributions.forEachIndexed { index, values ->
            val mean = values.average()
            val med = median(values)
            val variance = values.map { (it - mean) * (it - mean) }.average()
            val sd = kotlin.math.sqrt(variance)
            val skew = if (sd > 0.0) values.map { ((it - mean) / sd).let { z -> z * z * z } }.average() else 0.0
            result.append("${labels[index]} bootstrap mean | %.4f\n".format(mean))
            result.append("${labels[index]} bootstrap median | %.4f\n".format(med))
            result.append("${labels[index]} mean-median difference | %.4f\n".format(mean - med))
            result.append("${labels[index]} bootstrap SD | %.4f\n".format(sd))
            result.append("${labels[index]} bootstrap skewness | %.4f\n\n".format(skew))
        }
        result.append("Interpretation | Mean-median difference and skewness summarize bootstrap distribution shape; values are descriptive.\n")
        result.append("This profile does not establish causality or prediction.\n")
    }

fun appendStep108BootstrapConvergence(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 108 - BOOTSTRAP CONVERGENCE ANALYSIS\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        if (gaps.size < 3) {
            result.append("At least three valid cross-shell links are required.\n")
            result.append("Bootstrap convergence analysis unavailable.\n")
            return
        }
        fun median(values: List<Double>): Double {
            val s = values.sorted()
            return if (s.size % 2 == 1) s[s.size / 2] else (s[s.size / 2 - 1] + s[s.size / 2]) / 2.0
        }
        fun metric(sample: List<Int>): List<Double> {
            val v = sample.map { it.toDouble() }
            val med = median(v)
            val s = v.sorted()
            val lower = s.take(s.size / 2)
            val upper = s.drop((s.size + 1) / 2)
            val q1 = if (lower.isNotEmpty()) median(lower) else med
            val q3 = if (upper.isNotEmpty()) median(upper) else med
            val mad = median(v.map { kotlin.math.abs(it - med) })
            return listOf(med, q3 - q1, mad, 1.4826 * mad)
        }
        val labels = listOf("Median", "IQR", "MAD", "MAD-based robust scale")
        val batchCount = 10
        val perBatch = 200
        val rng = java.util.Random(108L)
        val cumulative = labels.indices.map { ArrayList<Double>() }
        result.append("Valid cross-shell gap count | ${gaps.size}\n")
        result.append("Bootstrap batches | $batchCount\n")
        result.append("Resamples per batch | $perBatch\n")
        result.append("Total resamples | ${batchCount * perBatch}\n\n")
        repeat(batchCount) { batchIndex ->
            val batchValues = labels.indices.map { ArrayList<Double>(perBatch) }
            repeat(perBatch) {
                val sample = List(gaps.size) { gaps[rng.nextInt(gaps.size)] }
                val m = metric(sample)
                m.forEachIndexed { i, value ->
                    batchValues[i].add(value)
                    cumulative[i].add(value)
                }
            }
            result.append("Batch ${batchIndex + 1}:\n")
            labels.forEachIndexed { i, label ->
                result.append("$label batch mean | %.4f\n".format(batchValues[i].average()))
            }
            result.append("\n")
        }
        result.append("Cumulative convergence summary:\n")
        labels.forEachIndexed { i, label ->
            val values = cumulative[i]
            val overallMean = values.average()
            val overallSD = kotlin.math.sqrt(values.map { (it - overallMean) * (it - overallMean) }.average())
            val lastBatch = values.takeLast(perBatch).average()
            result.append("$label cumulative mean | %.4f\n".format(overallMean))
            result.append("$label cumulative SD | %.4f\n".format(overallSD))
            result.append("$label last-batch vs cumulative mean difference | %.4f\n".format(lastBatch - overallMean))
        }
        result.append("\nInterpretation | Batch summaries and last-batch differences provide a descriptive convergence check.\n")
        result.append("Convergence diagnostics are descriptive and do not establish causality or prediction.\n")
    }

fun appendStep109BootstrapConvergenceDiagnostics(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 109 - BOOTSTRAP CONVERGENCE DIAGNOSTICS\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        if (gaps.size < 3) {
            result.append("At least three valid cross-shell links are required.\n")
            result.append("Convergence diagnostics unavailable.\n")
            return
        }
        fun median(values: List<Double>): Double {
            val s = values.sorted()
            return if (s.size % 2 == 1) s[s.size / 2]
            else (s[s.size / 2 - 1] + s[s.size / 2]) / 2.0
        }
        fun metrics(sample: List<Int>): List<Double> {
            val v = sample.map { it.toDouble() }
            val med = median(v)
            val sorted = v.sorted()
            val lower = sorted.take(sorted.size / 2)
            val upper = sorted.drop((sorted.size + 1) / 2)
            val q1 = if (lower.isNotEmpty()) median(lower) else med
            val q3 = if (upper.isNotEmpty()) median(upper) else med
            val mad = median(v.map { kotlin.math.abs(it - med) })
            return listOf(med, q3 - q1, mad, 1.4826 * mad)
        }
        val labels = listOf("Median", "IQR", "MAD", "MAD-based robust scale")
        val batches = 10
        val perBatch = 200
        val rng = java.util.Random(109L)
        val batchMeans = labels.indices.map { ArrayList<Double>() }
        repeat(batches) { batch ->
            val collected = labels.indices.map { ArrayList<Double>() }
            repeat(perBatch) {
                val sample = List(gaps.size) { gaps[rng.nextInt(gaps.size)] }
                metrics(sample).forEachIndexed { i, value -> collected[i].add(value) }
            }
            labels.indices.forEach { i -> batchMeans[i].add(collected[i].average()) }
        }
        result.append("Bootstrap batches | $batches\n")
        result.append("Resamples per batch | $perBatch\n")
        result.append("Diagnostic tolerance | 5% of absolute cumulative mean (minimum tolerance 0.0001)\n\n")
        labels.forEachIndexed { i, label ->
            val values = batchMeans[i]
            val cumulative = values.runningFold(0.0) { acc, value -> acc + value }
                .drop(1).mapIndexed { index, sum -> sum / (index + 1) }
            val cumulativeMean = values.average()
            val deviations = values.map { it - cumulativeMean }
            val maxDeviation = deviations.maxOf { kotlin.math.abs(it) }
            val firstHalf = values.take(batches / 2).average()
            val secondHalf = values.drop(batches / 2).average()
            val trendDifference = secondHalf - firstHalf
            val tolerance = kotlin.math.max(kotlin.math.abs(cumulativeMean) * 0.05, 0.0001)
            val stable = maxDeviation <= tolerance && kotlin.math.abs(trendDifference) <= tolerance
            result.append("$label batch mean | %.4f\n".format(cumulativeMean))
            result.append("$label maximum batch deviation | %.4f\n".format(maxDeviation))
            result.append("$label first-half vs second-half difference | %.4f\n".format(trendDifference))
            result.append("$label tolerance | %.4f\n".format(tolerance))
            result.append("$label diagnostic | ${if (stable) "STABLE (within heuristic tolerance)" else "CHECK VARIABILITY"}\n\n")
        }
        result.append("Interpretation | Stability flags use a descriptive heuristic, not a formal convergence proof.\n")
        result.append("Diagnostics are descriptive only and do not establish causality or prediction.\n")
    }

fun appendStep110CompositeBootstrapStabilityIndex(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 110 - COMPOSITE BOOTSTRAP STABILITY INDEX\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        if (gaps.size < 3) {
            result.append("At least three valid cross-shell links are required.\n")
            result.append("Composite Stability Index unavailable.\n")
            return
        }
        fun median(values: List<Double>): Double {
            val sorted = values.sorted()
            return if (sorted.size % 2 == 1) sorted[sorted.size / 2]
            else (sorted[sorted.size / 2 - 1] + sorted[sorted.size / 2]) / 2.0
        }
        fun metricValues(sample: List<Int>): List<Double> {
            val v = sample.map { it.toDouble() }
            val med = median(v)
            val sorted = v.sorted()
            val lower = sorted.take(sorted.size / 2)
            val upper = sorted.drop((sorted.size + 1) / 2)
            val q1 = if (lower.isNotEmpty()) median(lower) else med
            val q3 = if (upper.isNotEmpty()) median(upper) else med
            val mad = median(v.map { kotlin.math.abs(it - med) })
            return listOf(med, q3 - q1, mad, 1.4826 * mad)
        }
        val labels = listOf("Median", "IQR", "MAD", "MAD-based robust scale")
        val batches = 10
        val perBatch = 200
        val rng = java.util.Random(110L)
        val batchValues = labels.indices.map { ArrayList<Double>() }
        repeat(batches) {
            val collected = labels.indices.map { ArrayList<Double>() }
            repeat(perBatch) {
                val sample = List(gaps.size) { gaps[rng.nextInt(gaps.size)] }
                metricValues(sample).forEachIndexed { i, value -> collected[i].add(value) }
            }
            labels.indices.forEach { i -> batchValues[i].add(collected[i].average()) }
        }
        result.append("Bootstrap batches | $batches\n")
        result.append("Resamples per batch | $perBatch\n")
        result.append("Composite score range | 0 to 100\n")
        result.append("Component tolerance | max(5% of absolute batch mean, 0.0001)\n\n")
        var totalScore = 0.0
        labels.forEachIndexed { i, label ->
            val values = batchValues[i]
            val mean = values.average()
            val tolerance = kotlin.math.max(kotlin.math.abs(mean) * 0.05, 0.0001)
            val maxDeviation = values.maxOf { kotlin.math.abs(it - mean) }
            val trend = values.drop(batches / 2).average() - values.take(batches / 2).average()
            val deviationScore = (100.0 * (1.0 - maxDeviation / tolerance)).coerceIn(0.0, 100.0)
            val trendScore = (100.0 * (1.0 - kotlin.math.abs(trend) / tolerance)).coerceIn(0.0, 100.0)
            val componentScore = (deviationScore + trendScore) / 2.0
            totalScore += componentScore
            result.append("$label deviation score | %.2f / 100\n".format(deviationScore))
            result.append("$label trend score | %.2f / 100\n".format(trendScore))
            result.append("$label component score | %.2f / 100\n\n".format(componentScore))
        }
        val composite = totalScore / labels.size
        val category = when {
            composite >= 80.0 -> "HIGH heuristic stability"
            composite >= 60.0 -> "MODERATE heuristic stability"
            else -> "LOW heuristic stability"
        }
        result.append("Composite Bootstrap Stability Index | %.2f / 100\n".format(composite))
        result.append("Composite interpretation | $category\n")
        result.append("Scoring note | Average of four metric components, each combining deviation and half-to-half trend scores.\n")
        result.append("Limitations | This heuristic index is not a formal statistical test, proof of convergence, causal result, or predictive score.\n")
        result.append("Statistics are descriptive only.\n")
    }

fun appendStep111WeightSensitivity(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 111 - COMPOSITE STABILITY WEIGHT SENSITIVITY\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        if (gaps.size < 3) {
            result.append("At least three valid cross-shell links are required.\n")
            result.append("Weight sensitivity analysis unavailable.\n")
            return
        }
        fun median(values: List<Double>): Double {
            val sorted = values.sorted()
            return if (sorted.size % 2 == 1) sorted[sorted.size / 2]
            else (sorted[sorted.size / 2 - 1] + sorted[sorted.size / 2]) / 2.0
        }
        fun metrics(sample: List<Int>): List<Double> {
            val v = sample.map { it.toDouble() }
            val med = median(v)
            val sorted = v.sorted()
            val lo = sorted.take(sorted.size / 2)
            val hi = sorted.drop((sorted.size + 1) / 2)
            val q1 = if (lo.isNotEmpty()) median(lo) else med
            val q3 = if (hi.isNotEmpty()) median(hi) else med
            val mad = median(v.map { kotlin.math.abs(it - med) })
            return listOf(med, q3-q1, mad, 1.4826*mad)
        }
        val labels = listOf("Median", "IQR", "MAD", "MAD-based robust scale")
        val batches = 10
        val perBatch = 200
        val rng = java.util.Random(111L)
        val componentScores = MutableList(4) { 0.0 }
        repeat(4) { metricIndex ->
            val batchMeans = ArrayList<Double>()
            repeat(batches) {
                val sampleMetrics = ArrayList<Double>()
                repeat(perBatch) {
                    val sample = List(gaps.size) { gaps[rng.nextInt(gaps.size)] }
                    sampleMetrics.add(metrics(sample)[metricIndex])
                }
                batchMeans.add(sampleMetrics.average())
            }
            val mean = batchMeans.average()
            val tolerance = kotlin.math.max(kotlin.math.abs(mean)*0.05, 0.0001)
            val maxDeviation = batchMeans.maxOf { kotlin.math.abs(it-mean) }
            val trend = batchMeans.drop(5).average()-batchMeans.take(5).average()
            val dScore = (100.0*(1.0-maxDeviation/tolerance)).coerceIn(0.0,100.0)
            val tScore = (100.0*(1.0-kotlin.math.abs(trend)/tolerance)).coerceIn(0.0,100.0)
            componentScores[metricIndex]=(dScore+tScore)/2.0
            result.append("${labels[metricIndex]} baseline component | %.2f / 100\n".format(componentScores[metricIndex]))
        }
        val scenarios = listOf(
            "Equal weight" to listOf(0.25,0.25,0.25,0.25),
            "Median emphasis" to listOf(0.40,0.20,0.20,0.20),
            "IQR emphasis" to listOf(0.20,0.40,0.20,0.20),
            "MAD emphasis" to listOf(0.20,0.20,0.40,0.20),
            "Robust scale emphasis" to listOf(0.20,0.20,0.20,0.40)
        )
        result.append("\nScenario scores:\n")
        val scores = ArrayList<Double>()
        scenarios.forEach { (name, weights) ->
            val score = componentScores.indices.sumOf { componentScores[it]*weights[it] }
            scores.add(score)
            result.append("$name | %.2f / 100 | weights ".format(score))
            result.append(weights.joinToString(", ") { "%.2f".format(it) })
            result.append("\n")
        }
        val range = scores.maxOrNull()!!-scores.minOrNull()!!
        result.append("\nWeight-sensitivity score range | %.2f points\n".format(range))
        result.append("Interpretation | Smaller score range indicates less sensitivity to the tested weight scenarios.\n")
        result.append("Scenarios are illustrative, not empirically validated weighting schemes.\n")
        result.append("Limitations | Heuristic sensitivity analysis; not a formal statistical test or predictive measure.\n")
        result.append("Statistics are descriptive only.\n")
    }

fun appendStep112RankConsistency(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 112 - COMPOSITE STABILITY RANK CONSISTENCY\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        if (gaps.size < 3) {
            result.append("At least three valid cross-shell links are required.\n")
            result.append("Rank consistency analysis unavailable.\n")
            return
        }
        fun median(values: List<Double>): Double {
            val sorted = values.sorted()
            return if (sorted.size % 2 == 1) sorted[sorted.size / 2]
            else (sorted[sorted.size / 2 - 1] + sorted[sorted.size / 2]) / 2.0
        }
        fun metrics(sample: List<Int>): List<Double> {
            val v = sample.map { it.toDouble() }
            val med = median(v)
            val sorted = v.sorted()
            val lower = sorted.take(sorted.size / 2)
            val upper = sorted.drop((sorted.size + 1) / 2)
            val q1 = if (lower.isNotEmpty()) median(lower) else med
            val q3 = if (upper.isNotEmpty()) median(upper) else med
            val mad = median(v.map { kotlin.math.abs(it - med) })
            return listOf(med, q3 - q1, mad, 1.4826 * mad)
        }
        val names = listOf("Median", "IQR", "MAD", "MAD-based robust scale")
        val rng = java.util.Random(112L)
        val componentScores = MutableList(4) { 0.0 }
        repeat(4) { metricIndex ->
            val batchScores = ArrayList<Double>()
            repeat(10) {
                val batchValues = ArrayList<Double>()
                repeat(200) {
                    val sample = List(gaps.size) { gaps[rng.nextInt(gaps.size)] }
                    batchValues.add(metrics(sample)[metricIndex])
                }
                batchScores.add(batchValues.average())
            }
            val mean = batchScores.average()
            val tolerance = kotlin.math.max(kotlin.math.abs(mean) * 0.05, 0.0001)
            val deviation = batchScores.maxOf { kotlin.math.abs(it - mean) }
            val trend = batchScores.drop(5).average() - batchScores.take(5).average()
            val dScore = (100.0 * (1.0 - deviation / tolerance)).coerceIn(0.0, 100.0)
            val tScore = (100.0 * (1.0 - kotlin.math.abs(trend) / tolerance)).coerceIn(0.0, 100.0)
            componentScores[metricIndex] = (dScore + tScore) / 2.0
        }
        val scenarios = listOf(
            "Equal weight" to listOf(0.25, 0.25, 0.25, 0.25),
            "Median emphasis" to listOf(0.40, 0.20, 0.20, 0.20),
            "IQR emphasis" to listOf(0.20, 0.40, 0.20, 0.20),
            "MAD emphasis" to listOf(0.20, 0.20, 0.40, 0.20),
            "Robust scale emphasis" to listOf(0.20, 0.20, 0.20, 0.40)
        )
        val rankTotals = MutableList(4) { 0.0 }
        val rankLists = MutableList(4) { mutableListOf<Int>() }
        result.append("Component scores used for ranking (heuristic):\n")
        names.indices.forEach { i -> result.append("${names[i]} | %.2f / 100\n".format(componentScores[i])) }
        result.append("\nScenario contribution ranks (1 = largest weighted contribution):\n")
        scenarios.forEach { (scenario, weights) ->
            val contributions = names.indices.map { i -> componentScores[i] * weights[i] }
            val order = contributions.indices.sortedByDescending { contributions[it] }
            val ranks = MutableList(4) { 0 }
            order.forEachIndexed { rank, index -> ranks[index] = rank + 1 }
            names.indices.forEach { i ->
                rankTotals[i] += ranks[i]
                rankLists[i].add(ranks[i])
            }
            result.append("$scenario | ")
            result.append(names.indices.joinToString("; ") { "${names[it]}=${ranks[it]}" })
            result.append("\n")
        }
        result.append("\nAverage rank and rank range across scenarios:\n")
        names.indices.forEach { i ->
            val averageRank = rankTotals[i] / scenarios.size
            val minRank = rankLists[i].minOrNull() ?: 0
            val maxRank = rankLists[i].maxOrNull() ?: 0
            result.append("${names[i]} | average rank %.2f | range %d-%d\n".format(averageRank, minRank, maxRank))
        }
        val ranges = names.indices.map { (rankLists[it].maxOrNull() ?: 0) - (rankLists[it].minOrNull() ?: 0) }
        result.append("\nRank consistency summary | ")
        result.append(if (ranges.all { it == 0 }) "Ranks unchanged across tested scenarios."
            else "Rank shifts occur under the tested weighting scenarios.")
        result.append("\nInterpretation | Rank results describe relative weighted contributions within illustrative scenarios only.\n")
        result.append("Limitations | Heuristic sensitivity analysis; ranks are not validated or predictive.\n")
    }

fun appendStep113RankAgreementCorrelation(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 113 - RANK AGREEMENT & CORRELATION PROFILE\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        if (gaps.size < 3) {
            result.append("At least three valid cross-shell links are required.\n")
            result.append("Rank agreement analysis unavailable.\n")
            return
        }
        fun median(values: List<Double>): Double {
            val sorted = values.sorted()
            return if (sorted.size % 2 == 1) sorted[sorted.size / 2]
            else (sorted[sorted.size / 2 - 1] + sorted[sorted.size / 2]) / 2.0
        }
        fun metrics(sample: List<Int>): List<Double> {
            val v = sample.map { it.toDouble() }
            val med = median(v)
            val sorted = v.sorted()
            val lower = sorted.take(sorted.size / 2)
            val upper = sorted.drop((sorted.size + 1) / 2)
            val q1 = if (lower.isNotEmpty()) median(lower) else med
            val q3 = if (upper.isNotEmpty()) median(upper) else med
            val mad = median(v.map { kotlin.math.abs(it - med) })
            return listOf(med, q3 - q1, mad, 1.4826 * mad)
        }
        val names = listOf("Median", "IQR", "MAD", "MAD-based robust scale")
        val rng = java.util.Random(113L)
        val componentScores = MutableList(4) { 0.0 }
        repeat(4) { metricIndex ->
            val batchScores = ArrayList<Double>()
            repeat(10) {
                val batchValues = ArrayList<Double>()
                repeat(200) {
                    val sample = List(gaps.size) { gaps[rng.nextInt(gaps.size)] }
                    batchValues.add(metrics(sample)[metricIndex])
                }
                batchScores.add(batchValues.average())
            }
            val mean = batchScores.average()
            val tolerance = kotlin.math.max(kotlin.math.abs(mean) * 0.05, 0.0001)
            val deviation = batchScores.maxOf { kotlin.math.abs(it - mean) }
            val trend = batchScores.drop(5).average() - batchScores.take(5).average()
            val dScore = (100.0 * (1.0 - deviation / tolerance)).coerceIn(0.0, 100.0)
            val tScore = (100.0 * (1.0 - kotlin.math.abs(trend) / tolerance)).coerceIn(0.0, 100.0)
            componentScores[metricIndex] = (dScore + tScore) / 2.0
        }
        val scenarios = listOf(
            "Equal weight" to listOf(0.25, 0.25, 0.25, 0.25),
            "Median emphasis" to listOf(0.40, 0.20, 0.20, 0.20),
            "IQR emphasis" to listOf(0.20, 0.40, 0.20, 0.20),
            "MAD emphasis" to listOf(0.20, 0.20, 0.40, 0.20),
            "Robust scale emphasis" to listOf(0.20, 0.20, 0.20, 0.40)
        )
        val rankVectors = scenarios.map { (_, weights) ->
            val contributions = names.indices.map { componentScores[it] * weights[it] }
            val order = contributions.indices.sortedByDescending { contributions[it] }
            val ranks = MutableList(4) { 0 }
            order.forEachIndexed { rank, index -> ranks[index] = rank + 1 }
            ranks
        }
        result.append("Scenario pair comparison (4 components):\n")
        var pairCount = 0
        var exactPositionSum = 0.0
        var concordantPairs = 0
        var totalPairs = 0
        for (a in rankVectors.indices) {
            for (b in a + 1 until rankVectors.size) {
                pairCount++
                val ra = rankVectors[a]
                val rb = rankVectors[b]
                val exact = ra.indices.count { ra[it] == rb[it] }
                val exactPct = exact / 4.0 * 100.0
                exactPositionSum += exactPct
                var concordance = 0
                for (i in ra.indices) for (j in i + 1 until ra.size) {
                    val signA = ra[i] - ra[j]
                    val signB = rb[i] - rb[j]
                    if (signA == signB) concordance++
                }
                concordantPairs += concordance
                totalPairs += 6
                result.append("${scenarios[a].first} vs ${scenarios[b].first} | exact position agreement %.2f%% | pair order agreement %.2f%%\n".format(exactPct, concordance / 6.0 * 100.0))
            }
        }
        val averageExactAgreement = if (pairCount > 0) exactPositionSum / pairCount else 0.0
        val overallPairAgreement = if (totalPairs > 0) concordantPairs / totalPairs.toDouble() * 100.0 else 0.0
        result.append("\nAverage exact-position agreement across scenario pairs | %.2f%%\n".format(averageExactAgreement))
        result.append("Overall pair-order agreement | %.2f%%\n".format(overallPairAgreement))
        result.append("\nSpearman-style rank correlation (scenario pairs):\n")
        for (a in rankVectors.indices) for (b in a + 1 until rankVectors.size) {
            val ra = rankVectors[a].map { it.toDouble() }
            val rb = rankVectors[b].map { it.toDouble() }
            val meanA = ra.average()
            val meanB = rb.average()
            val covariance = ra.indices.sumOf { (ra[it] - meanA) * (rb[it] - meanB) }
            val denomA = kotlin.math.sqrt(ra.sumOf { (it - meanA) * (it - meanA) })
            val denomB = kotlin.math.sqrt(rb.sumOf { (it - meanB) * (it - meanB) })
            val rho = if (denomA > 0.0 && denomB > 0.0) covariance / (denomA * denomB) else 0.0
            result.append("${scenarios[a].first} vs ${scenarios[b].first} | rho %.4f\n".format(rho))
        }
        result.append("\nSummary | Average exact-position agreement %.2f%%; overall pair-order agreement %.2f%%.\n".format(averageExactAgreement, overallPairAgreement))
        result.append("Limitations | Rank comparisons are descriptive and heuristic; they are not validated predictive or inferential statistics.\n")
    }

fun appendStep114RankAgreementRobustness(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 114 - RANK AGREEMENT ROBUSTNESS PROFILE\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        if (gaps.size < 3) {
            result.append("At least three valid cross-shell links are required.\n")
            result.append("Leave-one-scenario-out rank robustness unavailable.\n")
            return
        }
        fun median(values: List<Double>): Double {
            val s = values.sorted()
            return if (s.size % 2 == 1) s[s.size / 2]
            else (s[s.size / 2 - 1] + s[s.size / 2]) / 2.0
        }
        fun metrics(sample: List<Int>): List<Double> {
            val v = sample.map { it.toDouble() }
            val med = median(v)
            val sorted = v.sorted()
            val lower = sorted.take(sorted.size / 2)
            val upper = sorted.drop((sorted.size + 1) / 2)
            val q1 = if (lower.isNotEmpty()) median(lower) else med
            val q3 = if (upper.isNotEmpty()) median(upper) else med
            val mad = median(v.map { kotlin.math.abs(it - med) })
            return listOf(med, q3 - q1, mad, 1.4826 * mad)
        }
        val names = listOf("Median", "IQR", "MAD", "MAD-based robust scale")
        val rng = java.util.Random(114L)
        val componentScores = MutableList(4) { 0.0 }
        repeat(4) { k ->
            val batchMeans = List(10) {
                List(200) {
                    val sample = List(gaps.size) { gaps[rng.nextInt(gaps.size)] }
                    metrics(sample)[k]
                }.average()
            }
            val mean = batchMeans.average()
            val tol = kotlin.math.max(kotlin.math.abs(mean) * 0.05, 0.0001)
            val deviation = batchMeans.maxOf { kotlin.math.abs(it - mean) }
            val trend = batchMeans.drop(5).average() - batchMeans.take(5).average()
            val dScore = (100.0 * (1.0 - deviation / tol)).coerceIn(0.0, 100.0)
            val tScore = (100.0 * (1.0 - kotlin.math.abs(trend) / tol)).coerceIn(0.0, 100.0)
            componentScores[k] = (dScore + tScore) / 2.0
        }
        val scenarios = listOf(
            "Equal weight" to listOf(0.25, 0.25, 0.25, 0.25),
            "Median emphasis" to listOf(0.40, 0.20, 0.20, 0.20),
            "IQR emphasis" to listOf(0.20, 0.40, 0.20, 0.20),
            "MAD emphasis" to listOf(0.20, 0.20, 0.40, 0.20),
            "Robust scale emphasis" to listOf(0.20, 0.20, 0.20, 0.40)
        )
        val vectors = scenarios.map { (_, weights) ->
            val contributions = names.indices.map { componentScores[it] * weights[it] }
            val order = contributions.indices.sortedByDescending { contributions[it] }
            val ranks = MutableList(4) { 0 }
            order.forEachIndexed { rank, idx -> ranks[idx] = rank + 1 }
            ranks
        }
        fun pairAgreement(indices: List<Int>): Pair<Double, Double> {
            if (indices.size < 2) return 0.0 to 0.0
            var exactSum = 0.0
            var pairOrderAgree = 0
            var pairOrderTotal = 0
            var comparisons = 0
            for (x in 0 until indices.size) for (y in x + 1 until indices.size) {
                comparisons++
                val ra = vectors[indices[x]]
                val rb = vectors[indices[y]]
                exactSum += ra.indices.count { ra[it] == rb[it] } / 4.0 * 100.0
                for (i in 0 until 4) for (j in i + 1 until 4) {
                    if ((ra[i] - ra[j]) == (rb[i] - rb[j])) pairOrderAgree++
                    pairOrderTotal++
                }
            }
            return (exactSum / comparisons) to (if (pairOrderTotal > 0) pairOrderAgree / pairOrderTotal.toDouble() * 100.0 else 0.0)
        }
        result.append("Leave-one-scenario-out results:\n")
        val exactScores = mutableListOf<Double>()
        val orderScores = mutableListOf<Double>()
        for (omit in scenarios.indices) {
            val retained = scenarios.indices.filter { it != omit }
            val (exact, order) = pairAgreement(retained)
            exactScores.add(exact)
            orderScores.add(order)
            result.append("Omit ${scenarios[omit].first} | exact-position agreement %.2f%% | pair-order agreement %.2f%%\n".format(exact, order))
        }
        val (fullExact, fullOrder) = pairAgreement(scenarios.indices.toList())
        result.append("\nFull scenario-set baseline | exact-position agreement %.2f%% | pair-order agreement %.2f%%\n".format(fullExact, fullOrder))
        result.append("LOSO exact-position agreement range | %.2f%% to %.2f%%\n".format(exactScores.minOrNull() ?: 0.0, exactScores.maxOrNull() ?: 0.0))
        result.append("LOSO pair-order agreement range | %.2f%% to %.2f%%\n".format(orderScores.minOrNull() ?: 0.0, orderScores.maxOrNull() ?: 0.0))
        result.append("LOSO sensitivity | maximum absolute exact-agreement shift from baseline %.2f percentage points\n".format(exactScores.maxOfOrNull { kotlin.math.abs(it - fullExact) } ?: 0.0))
        result.append("LOSO sensitivity | maximum absolute pair-order shift from baseline %.2f percentage points\n".format(orderScores.maxOfOrNull { kotlin.math.abs(it - fullOrder) } ?: 0.0))
        result.append("Interpretation | Ranges summarize how aggregate rank agreement changes when one weighting scenario is omitted.\n")
        result.append("Limitations | Descriptive, heuristic sensitivity analysis; not validated inferential or predictive statistics.\n")
    }

fun appendStep115MultiScenarioRankStability(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 115 - MULTI-SCENARIO RANK STABILITY SUMMARY\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        if (gaps.size < 3) {
            result.append("At least three valid cross-shell links are required.\n")
            result.append("Multi-scenario rank stability summary unavailable.\n")
            return
        }
        fun median(values: List<Double>): Double {
            val sorted = values.sorted()
            return if (sorted.size % 2 == 1) sorted[sorted.size / 2]
            else (sorted[sorted.size / 2 - 1] + sorted[sorted.size / 2]) / 2.0
        }
        fun metric(sample: List<Int>): List<Double> {
            val v = sample.map { it.toDouble() }
            val med = median(v)
            val sorted = v.sorted()
            val lower = sorted.take(sorted.size / 2)
            val upper = sorted.drop((sorted.size + 1) / 2)
            val q1 = if (lower.isNotEmpty()) median(lower) else med
            val q3 = if (upper.isNotEmpty()) median(upper) else med
            val mad = median(v.map { kotlin.math.abs(it - med) })
            return listOf(med, q3 - q1, mad, 1.4826 * mad)
        }
        val componentNames = listOf("Median", "IQR", "MAD", "MAD-based robust scale")
        val scenarios = listOf(
            "Equal weight" to listOf(0.25, 0.25, 0.25, 0.25),
            "Median emphasis" to listOf(0.40, 0.20, 0.20, 0.20),
            "IQR emphasis" to listOf(0.20, 0.40, 0.20, 0.20),
            "MAD emphasis" to listOf(0.20, 0.20, 0.40, 0.20),
            "Robust scale emphasis" to listOf(0.20, 0.20, 0.20, 0.40)
        )
        val rng = java.util.Random(115L)
        val componentScores = MutableList(4) { 0.0 }
        for (k in 0..3) {
            val batches = List(10) {
                List(200) {
                    val sample = List(gaps.size) { gaps[rng.nextInt(gaps.size)] }
                    metric(sample)[k]
                }.average()
            }
            val mean = batches.average()
            val tolerance = kotlin.math.max(kotlin.math.abs(mean) * 0.05, 0.0001)
            val maxDeviation = batches.maxOf { kotlin.math.abs(it - mean) }
            val trend = batches.drop(5).average() - batches.take(5).average()
            val deviationScore = (100.0 * (1.0 - maxDeviation / tolerance)).coerceIn(0.0, 100.0)
            val trendScore = (100.0 * (1.0 - kotlin.math.abs(trend) / tolerance)).coerceIn(0.0, 100.0)
            componentScores[k] = (deviationScore + trendScore) / 2.0
        }
        val scenarioRanks = scenarios.map { (_, weights) ->
            val weighted = componentScores.indices.map { componentScores[it] * weights[it] }
            val sortedIndices = weighted.indices.sortedByDescending { weighted[it] }
            val ranks = MutableList(4) { 0 }
            sortedIndices.forEachIndexed { rank, idx -> ranks[idx] = rank + 1 }
            ranks
        }
        val rankLists = componentNames.indices.map { idx -> scenarioRanks.map { it[idx] } }
        result.append("Scenarios analyzed | ${scenarios.size}\n")
        result.append("Components assessed | ${componentNames.size}\n\n")
        result.append("Scenario agreement matrix | diagonal=100%, off-diagonal reports exact-position component agreement\n")
        for (a in scenarios.indices) {
            val row = scenarios.indices.map { b ->
                if (a == b) 100.0 else {
                    (0..3).count { scenarioRanks[a][it] == scenarioRanks[b][it] } / 4.0 * 100.0
                }
            }
            result.append(scenarios[a].first + " | " + row.joinToString(" | ") { "%.1f%%".format(it) } + "\n")
        }
        result.append("\nComponent rank summary across scenarios\n")
        for (i in componentNames.indices) {
            val ranks = rankLists[i]
            val avgRank = ranks.average()
            val range = (ranks.maxOrNull() ?: 0) - (ranks.minOrNull() ?: 0)
            val topFrequency = ranks.count { it == 1 } / scenarios.size.toDouble() * 100.0
            val consistentFrequency = ranks.count { it == avgRank.roundToInt() } / scenarios.size.toDouble() * 100.0
            result.append("${componentNames[i]} | average rank %.2f | rank range %d | top-rank frequency %.1f%% | rounded-average-rank frequency %.1f%%\n".format(avgRank, range, topFrequency, consistentFrequency))
        }
        val allPairAgreement = (scenarios.indices.flatMap { a ->
            (a + 1 until scenarios.size).map { b ->
                (0..3).count { scenarioRanks[a][it] == scenarioRanks[b][it] } / 4.0 * 100.0
            }
        }).average()
        result.append("\nMean pairwise exact-position agreement | %.2f%%\n".format(allPairAgreement))
        result.append("Interpretation | Summarizes ranking consistency across the defined weighting scenarios.\n")
        result.append("Limitations | Heuristic, descriptive sensitivity summary; not validated inferential or predictive statistics.\n")
    }

fun appendStep116RankStabilityConsensusProfile(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 116 - RANK STABILITY CONSENSUS & CONFIDENCE PROFILE\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        if (gaps.size < 3) {
            result.append("At least three valid cross-shell links are required.\n")
            result.append("Consensus profile unavailable.\n")
            return
        }
        fun median116(values: List<Double>): Double {
            val sorted = values.sorted()
            return if (sorted.size % 2 == 1) sorted[sorted.size / 2]
            else (sorted[sorted.size / 2 - 1] + sorted[sorted.size / 2]) / 2.0
        }
        fun metrics116(sample: List<Int>): List<Double> {
            val values = sample.map { it.toDouble() }
            val med = median116(values)
            val sorted = values.sorted()
            val lower = sorted.take(sorted.size / 2)
            val upper = sorted.drop((sorted.size + 1) / 2)
            val q1 = if (lower.isNotEmpty()) median116(lower) else med
            val q3 = if (upper.isNotEmpty()) median116(upper) else med
            val mad = median116(values.map { kotlin.math.abs(it - med) })
            return listOf(med, q3 - q1, mad, 1.4826 * mad)
        }
        val names = listOf("Median", "IQR", "MAD", "MAD-based robust scale")
        val scenarios = listOf(
            listOf(0.25, 0.25, 0.25, 0.25),
            listOf(0.40, 0.20, 0.20, 0.20),
            listOf(0.20, 0.40, 0.20, 0.20),
            listOf(0.20, 0.20, 0.40, 0.20),
            listOf(0.20, 0.20, 0.20, 0.40)
        )
        val rng = java.util.Random(116L)
        val scores = MutableList(4) { 0.0 }
        for (k in 0..3) {
            val batches = List(10) {
                List(200) {
                    val sample = List(gaps.size) { gaps[rng.nextInt(gaps.size)] }
                    metrics116(sample)[k]
                }.average()
            }
            val mean = batches.average()
            val tolerance = kotlin.math.max(kotlin.math.abs(mean) * 0.05, 0.0001)
            val maxDeviation = batches.maxOf { kotlin.math.abs(it - mean) }
            val trend = batches.drop(5).average() - batches.take(5).average()
            val deviationScore = (100.0 * (1.0 - maxDeviation / tolerance)).coerceIn(0.0, 100.0)
            val trendScore = (100.0 * (1.0 - kotlin.math.abs(trend) / tolerance)).coerceIn(0.0, 100.0)
            scores[k] = (deviationScore + trendScore) / 2.0
        }
        val scenarioRanks = scenarios.map { weights ->
            val weighted = scores.indices.map { scores[it] * weights[it] }
            val ordered = weighted.indices.sortedByDescending { weighted[it] }
            val ranks = MutableList(4) { 0 }
            ordered.forEachIndexed { rank, index -> ranks[index] = rank + 1 }
            ranks
        }
        result.append("Consensus profile across five weighting scenarios\n")
        result.append("Component | Mean rank | Rank range | Top-rank frequency | Top-3 frequency | Consensus score\n")
        for (i in names.indices) {
            val ranks = scenarioRanks.map { it[i] }
            val meanRank = ranks.average()
            val rankRange = (ranks.maxOrNull() ?: 0) - (ranks.minOrNull() ?: 0)
            val top1 = ranks.count { it == 1 } / scenarios.size.toDouble() * 100.0
            val top3 = ranks.count { it <= 3 } / scenarios.size.toDouble() * 100.0
            val consensus = (top1 * 0.60 + top3 * 0.25 + (100.0 - rankRange * 25.0).coerceIn(0.0, 100.0) * 0.15)
            val classification = when {
                consensus >= 85.0 -> "High scenario consensus"
                consensus >= 65.0 -> "Moderate scenario consensus"
                else -> "Low scenario consensus"
            }
            result.append("${names[i]} | %.2f | %d | %.1f%% | %.1f%% | %.1f%% (%s)\n".format(meanRank, rankRange, top1, top3, consensus, classification))
        }
        result.append("\nConsensus score weights: top-rank frequency 60%, top-3 frequency 25%, rank-range stability 15%.\n")
        result.append("Interpretation | Consensus reflects stability under these five selected weighting scenarios only.\n")
        result.append("Limitations | This heuristic score is not a statistical confidence measure, validated prediction, or causal inference.\n")
    }

fun appendStep117ConsensusThresholdSensitivity(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 117 - CONSENSUS THRESHOLD SENSITIVITY PROFILE\n")
        result.append("=============================\n\n")
        val gaps117 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        if (gaps117.size < 3) {
            result.append("At least three valid cross-shell links are required.\n")
            result.append("Threshold sensitivity profile unavailable.\n")
            return
        }
        val median117 = gaps117.sorted().let { sorted ->
            if (sorted.size % 2 == 1) sorted[sorted.size / 2].toDouble()
            else (sorted[sorted.size / 2 - 1] + sorted[sorted.size / 2]) / 2.0
        }
        val mean117 = gaps117.average()
        val mad117 = gaps117.map { kotlin.math.abs(it - median117) }.sorted().let { sorted ->
            if (sorted.size % 2 == 1) sorted[sorted.size / 2].toDouble()
            else (sorted[sorted.size / 2 - 1] + sorted[sorted.size / 2]) / 2.0
        }
        val dispersion117 = if (mean117 != 0.0) mad117 / mean117 else 0.0
        val thresholds117 = listOf(60.0, 65.0, 70.0, 75.0, 80.0, 85.0)
        val baseConsensus117 = (100.0 * (1.0 - dispersion117)).coerceIn(0.0, 100.0)
        result.append("Robust summary inputs | link count: ${gaps117.size} | mean gap: %.4f | median gap: %.4f | MAD: %.4f\n".format(mean117, median117, mad117))
        result.append("Base heuristic consensus index | %.2f%%\n\n".format(baseConsensus117))
        result.append("Threshold | Classification | Distance from threshold\n")
        thresholds117.forEach { threshold ->
            val classification = when {
                baseConsensus117 >= threshold -> "Meets threshold"
                else -> "Below threshold"
            }
            val distance = baseConsensus117 - threshold
            result.append("%.1f%% | %s | %.2f points\n".format(threshold, classification, distance))
        }
        val nearest117 = thresholds117.minByOrNull { kotlin.math.abs(baseConsensus117 - it) } ?: 0.0
        result.append("\nNearest tested decision threshold | %.1f%%\n".format(nearest117))
        result.append("Interpretation | Shows how a heuristic index changes status under different cut-off values; thresholds are illustrative, not validated.\n")
        result.append("Limitations | This profile is descriptive sensitivity analysis and does not establish statistical confidence, prediction validity, or causal influence.\n")
    }

fun appendStep118ConsensusScoreDistribution(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 118 - CONSENSUS SCORE DISTRIBUTION & SEPARATION PROFILE\n")
        result.append("=============================\n\n")
        val gaps118 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        if (gaps118.size < 3) {
            result.append("At least three valid cross-shell links are required.\n")
            result.append("Consensus distribution profile unavailable.\n")
            return
        }
        val mean118 = gaps118.average()
        val median118 = gaps118.sorted().let { s ->
            if (s.size % 2 == 1) s[s.size / 2].toDouble()
            else (s[s.size / 2 - 1] + s[s.size / 2]) / 2.0
        }
        val mad118 = gaps118.map { kotlin.math.abs(it - median118) }.sorted().let { s ->
            if (s.size % 2 == 1) s[s.size / 2].toDouble()
            else (s[s.size / 2 - 1] + s[s.size / 2]) / 2.0
        }
        val score118 = (100.0 * (1.0 - (if (mean118 != 0.0) mad118 / mean118 else 0.0)).coerceIn(0.0, 1.0))
        result.append("Consensus heuristic score: %.2f%%\n".format(score118))
        result.append("Score basis: cross-shell gap median and median absolute deviation.\n")
        result.append("Score distribution bands (band | count | share):\n")
        val bands118 = listOf(0.0 to 19.999, 20.0 to 39.999, 40.0 to 59.999, 60.0 to 79.999, 80.0 to 100.0)
        var bandPopulation118 = 0
        bands118.forEach { (lo, hi) ->
            val count = if (score118 >= lo && score118 <= hi) 1 else 0
            bandPopulation118 += count
            result.append("%.0f-%.0f%% | %d | %.4f\n".format(lo, hi, count, count.toDouble()))
        }
        result.append("\nBand population: $bandPopulation118 score value represented.\n")
        result.append("Band separation (adjacent band midpoint difference): 20.00 score points.\n")
        result.append("Distribution summary: the current calculation yields one aggregate consensus score, not a population of independent scores; band counts therefore represent placement of this aggregate score only.\n")
        result.append("Limitations: this is a descriptive heuristic profile and is not validated statistical confidence or predictive evidence.\n")
    }

fun appendStep119ConsensusDistributionConcentration(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 119 - CONSENSUS DISTRIBUTION CONCENTRATION & DOMINANCE PROFILE\n")
        result.append("=============================\n\n")
        val gaps119 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        if (gaps119.isEmpty()) {
            result.append("No valid cross-shell gap observations available.\n")
            result.append("Concentration profile unavailable.\n")
            return
        }
        val maxGap119 = gaps119.maxOrNull()?.toDouble() ?: 0.0
        val normalized119 = gaps119.map { if (maxGap119 > 0.0) it.toDouble() / maxGap119 * 100.0 else 0.0 }
        val bands119 = listOf(0.0 to 19.999, 20.0 to 39.999, 40.0 to 59.999, 60.0 to 79.999, 80.0 to 100.0)
        val counts119 = bands119.map { (lo, hi) -> normalized119.count { it >= lo && it <= hi } }
        val total119 = counts119.sum()
        result.append("Normalized cross-shell gap distribution (band | count | share):\n")
        bands119.forEachIndexed { i, (lo, hi) ->
            val count = counts119[i]
            val share = if (total119 > 0) count.toDouble() / total119 else 0.0
            result.append("%.0f-%.0f%% | %d | %.4f\n".format(lo, hi, count, share))
        }
        val dominantIndex119 = counts119.indices.maxByOrNull { counts119[it] } ?: 0
        val dominantCount119 = counts119.getOrElse(dominantIndex119) { 0 }
        val dominantBand119 = bands119[dominantIndex119]
        val dominance119 = if (total119 > 0) dominantCount119.toDouble() / total119 else 0.0
        val shares119 = counts119.filter { it > 0 }.map { it.toDouble() / total119 }
        val concentration119 = shares119.sumOf { it * it }
        val entropy119 = if (shares119.size > 1) -shares119.sumOf { it * kotlin.math.ln(it) } / kotlin.math.ln(5.0) else 0.0
        result.append("\nDominant band: %.0f-%.0f%% (%d observations)\n".format(dominantBand119.first, dominantBand119.second, dominantCount119))
        result.append("Band dominance ratio: %.4f\n".format(dominance119))
        result.append("Band concentration index (sum of squared band shares): %.4f\n".format(concentration119))
        result.append("Normalized band entropy (0-1; higher indicates more spread across bands): %.4f\n".format(entropy119))
        result.append("Concentration/dispersion interpretation: ")
        result.append(if (dominance119 >= 0.60) "observations are concentrated in one normalized band.\n" else "observations are distributed across multiple normalized bands.\n")
        result.append("Distribution imbalance indicator (dominant share minus average band share): %.4f\n".format(dominance119 - 0.2))
        result.append("Normalization uses the maximum observed cross-shell gap in this calculation; bands describe this dataset only.\n")
        result.append("Limitations: descriptive distribution metrics are not validated statistical confidence or predictive evidence.\n")
    }

fun appendStep120ConcentrationStabilitySensitivity(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 120 - CONSENSUS CONCENTRATION STABILITY & SENSITIVITY PROFILE\n")
        result.append("=============================\n\n")
        val gaps120 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb).toDouble() else null
        }
        if (gaps120.isEmpty()) {
            result.append("No valid cross-shell gap observations available.\n")
            result.append("Concentration sensitivity profile unavailable.\n")
            return
        }
        val max120 = gaps120.maxOrNull() ?: 0.0
        val values120 = gaps120.map { if (max120 > 0.0) it / max120 * 100.0 else 0.0 }
        val shifts120 = listOf(0.0, 5.0, 10.0, 15.0)
        result.append("Band-boundary sensitivity scenarios (shift | dominant band | dominance ratio | concentration index | normalized entropy):\n")
        val scenarioDominants120 = mutableListOf<Int>()
        shifts120.forEach { shift ->
            val bounds = listOf(
                (0.0 + shift).coerceAtMost(20.0),
                (20.0 + shift).coerceAtMost(40.0),
                (40.0 + shift).coerceAtMost(60.0),
                (60.0 + shift).coerceAtMost(80.0),
                100.0
            )
            val counts = MutableList(5) { 0 }
            values120.forEach { value ->
                val index = bounds.indexOfFirst { value <= it }.coerceAtLeast(0).coerceAtMost(4)
                counts[index]++
            }
            val total = counts.sum()
            val dominantIndex = counts.indices.maxByOrNull { counts[it] } ?: 0
            scenarioDominants120.add(dominantIndex)
            val dominantRatio = if (total > 0) counts[dominantIndex].toDouble() / total else 0.0
            val shares = counts.filter { it > 0 }.map { it.toDouble() / total }
            val concentration = shares.sumOf { it * it }
            val entropy = if (shares.size > 1) -shares.sumOf { it * kotlin.math.ln(it) } / kotlin.math.ln(5.0) else 0.0
            result.append("%.0f | band %d | %.4f | %.4f | %.4f\n".format(shift, dominantIndex + 1, dominantRatio, concentration, entropy))
        }
        val uniqueDominants = scenarioDominants120.toSet().size
        val dominantStability = if (scenarioDominants120.isNotEmpty()) scenarioDominants120.count { it == scenarioDominants120[0] }.toDouble() / scenarioDominants120.size else 0.0
        result.append("\nDominant-band scenario count: ${scenarioDominants120.size}\n")
        result.append("Distinct dominant bands across scenarios: $uniqueDominants\n")
        result.append("Dominant-band stability ratio (relative to baseline): %.4f\n".format(dominantStability))
        result.append("Sensitivity interpretation: ")
        result.append(if (uniqueDominants == 1) "dominant band remained unchanged across tested boundary shifts.\n" else "dominant band changed under at least one tested boundary shift.\n")
        result.append("Scenario shifts are illustrative boundary perturbations and do not constitute statistical validation.\n")
        result.append("Limitations: descriptive sensitivity analysis only; no causal or predictive claim is implied.\n")
    }

fun appendStep121ConcentrationPatternPersistence(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 121 - CONCENTRATION PATTERN PERSISTENCE & RANK STABILITY\n")
        result.append("=============================\n\n")
        val gaps121 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb).toDouble() else null
        }
        if (gaps121.isEmpty()) {
            result.append("No valid cross-shell gap observations available.\n")
            result.append("Persistence profile unavailable.\n")
            return
        }
        val maximum121 = gaps121.maxOrNull() ?: 0.0
        val normalized121 = gaps121.map { if (maximum121 > 0.0) it / maximum121 * 100.0 else 0.0 }
        val shifts121 = listOf(0.0, 5.0, 10.0, 15.0, 20.0)
        val scenarioDominantBands121 = mutableListOf<Int>()
        val scenarioProfiles121 = mutableListOf<List<Int>>()
        result.append("Boundary-shift scenario band populations (shift | counts across 5 bands | dominant band):\n")
        shifts121.forEach { shift ->
            val boundaries = listOf(20.0 + shift, 40.0 + shift, 60.0 + shift, 80.0 + shift).map { it.coerceAtMost(100.0) }
            val counts = MutableList(5) { 0 }
            normalized121.forEach { v ->
                val index = boundaries.indexOfFirst { v <= it }.let { if (it < 0) 4 else it }
                counts[index]++
            }
            val dominant = counts.indices.maxByOrNull { counts[it] } ?: 0
            scenarioDominantBands121.add(dominant)
            scenarioProfiles121.add(counts)
            result.append("%.0f | %s | band %d\n".format(shift, counts.joinToString(", "), dominant + 1))
        }
        val baseline = scenarioProfiles121.firstOrNull() ?: emptyList()
        val populationAgreement121 = if (baseline.isNotEmpty() && scenarioProfiles121.size > 1) {
            scenarioProfiles121.drop(1).map { profile ->
                val denom = baseline.sum().coerceAtLeast(1)
                1.0 - baseline.indices.sumOf { i -> kotlin.math.abs(baseline[i] - profile.getOrElse(i) { 0 }) }.toDouble() / (2.0 * denom)
            }.average()
        } else 1.0
        val dominantPersistence121 = if (scenarioDominantBands121.isNotEmpty()) {
            scenarioDominantBands121.count { it == scenarioDominantBands121.first() }.toDouble() / scenarioDominantBands121.size
        } else 0.0
        val switching121 = scenarioDominantBands121.zipWithNext().count { it.first != it.second }
        val unique121 = scenarioDominantBands121.toSet().size
        result.append("\nDominant-band persistence relative to baseline: %.4f\n".format(dominantPersistence121))
        result.append("Adjacent scenario dominant-band switches: $switching121\n")
        result.append("Distinct dominant bands across scenarios: $unique121\n")
        result.append("Mean population-profile agreement with baseline (0-1): %.4f\n".format(populationAgreement121))
        result.append("Persistence summary: ")
        result.append(if (dominantPersistence121 >= 0.80 && populationAgreement121 >= 0.80) "dominant band and population profile show high agreement across these illustrative shifts.\n" else "at least one dominant-band or population-profile change is present across the illustrative shifts.\n")
        result.append("Interpretation is limited to sensitivity across chosen boundary shifts; it is not temporal persistence, statistical validation, or predictive evidence.\n")
    }

fun appendStep122ConcentrationTransitionAnalysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 122 - CONCENTRATION PROFILE TRANSITION & STRUCTURAL CHANGE ANALYSIS\n")
        result.append("=============================\n\n")
        val gaps122 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb).toDouble() else null
        }
        if (gaps122.isEmpty()) {
            result.append("No valid cross-shell gap observations available.\n")
            result.append("Transition profile unavailable.\n")
            return
        }
        val maxGap122 = gaps122.maxOrNull() ?: 0.0
        val normalized122 = gaps122.map { if (maxGap122 > 0.0) it / maxGap122 * 100.0 else 0.0 }
        val shifts122 = listOf(0.0, 5.0, 10.0, 15.0, 20.0)
        fun profile122(shift: Double): List<Int> {
            val bounds = listOf(20.0 + shift, 40.0 + shift, 60.0 + shift, 80.0 + shift).map { it.coerceAtMost(100.0) }
            val counts = MutableList(5) { 0 }
            normalized122.forEach { value ->
                val idx = bounds.indexOfFirst { value <= it }.let { if (it < 0) 4 else it }
                counts[idx]++
            }
            return counts
        }
        val profiles122 = shifts122.map { profile122(it) }
        result.append("Scenario population profiles (shift | band 1..5 counts):\n")
        shifts122.forEachIndexed { i, shift ->
            result.append("%.0f | %s\n".format(shift, profiles122[i].joinToString(", ")))
        }
        val transition122 = Array(5) { IntArray(5) }
        normalized122.forEach { value ->
            fun band122(shift: Double): Int {
                val bounds = listOf(20.0 + shift, 40.0 + shift, 60.0 + shift, 80.0 + shift).map { it.coerceAtMost(100.0) }
                return bounds.indexOfFirst { value <= it }.let { if (it < 0) 4 else it }
            }
            val start = band122(shifts122.first())
            val end = band122(shifts122.last())
            transition122[start][end]++
        }
        result.append("\nBaseline-to-final scenario transition matrix (rows=baseline bands; columns=final bands):\n")
        result.append("Band | " + (1..5).joinToString(" | ") { "B$it" } + "\n")
        for (row in 0..4) {
            result.append("B${row + 1} | " + transition122[row].joinToString(" | ") + "\n")
        }
        val total122 = normalized122.size
        val changed122 = normalized122.count { value ->
            val base = listOf(20.0, 40.0, 60.0, 80.0).indexOfFirst { value <= it }.let { if (it < 0) 4 else it }
            val finalBounds = listOf(40.0, 60.0, 80.0, 100.0)
            val fin = finalBounds.indexOfFirst { value <= it }.let { if (it < 0) 4 else it }
            base != fin
        }
        val changeRate122 = if (total122 > 0) changed122.toDouble() / total122 else 0.0
        result.append("\nObserved band transition count: $changed122 / $total122\n")
        result.append("Transition proportion (baseline vs final boundary scenario): %.4f\n".format(changeRate122))
        val absolutePopulationChange122 = profiles122.first().indices.sumOf { idx ->
            kotlin.math.abs(profiles122.first()[idx] - profiles122.last()[idx])
        }
        result.append("Total absolute band-population change: $absolutePopulationChange122\n")
        result.append("Structural-change summary: ")
        result.append(if (changeRate122 == 0.0 && absolutePopulationChange122 == 0) "band assignments and population counts were unchanged between these boundary scenarios.\n" else "band assignments or population counts changed between these boundary scenarios.\n")
        result.append("This is a descriptive boundary-scenario comparison only; it does not imply temporal change, causation, or predictive validity.\n")
    }

fun appendStep123TransitionStabilityPersistence(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 123 - TRANSITION STABILITY & CHANGE PERSISTENCE PROFILE\n")
        result.append("=============================\n\n")
        val gaps123 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb).toDouble() else null
        }
        if (gaps123.isEmpty()) {
            result.append("No valid cross-shell gap observations available.\n")
            result.append("Transition stability profile unavailable.\n")
            return
        }
        val maxGap123 = gaps123.maxOrNull() ?: 0.0
        val values123 = gaps123.map { if (maxGap123 > 0.0) it / maxGap123 * 100.0 else 0.0 }
        val shifts123 = listOf(0.0, 5.0, 10.0, 15.0, 20.0)
        fun band123(value: Double, shift: Double): Int {
            val bounds = listOf(20.0 + shift, 40.0 + shift, 60.0 + shift, 80.0 + shift).map { it.coerceAtMost(100.0) }
            val idx = bounds.indexOfFirst { value <= it }
            return if (idx < 0) 4 else idx
        }
        val scenarioBands123 = shifts123.map { shift -> values123.map { band123(it, shift) } }
        result.append("Adjacent-scenario persistence (shift pair | unchanged | changed | persistence ratio):\n")
        var totalTransitions123 = 0
        var totalUnchanged123 = 0
        var totalChanged123 = 0
        (0 until shifts123.size - 1).forEach { i ->
            val left = scenarioBands123[i]
            val right = scenarioBands123[i + 1]
            val unchanged = left.indices.count { left[it] == right[it] }
            val changed = left.size - unchanged
            val ratio = if (left.isNotEmpty()) unchanged.toDouble() / left.size else 0.0
            totalTransitions123 += left.size
            totalUnchanged123 += unchanged
            totalChanged123 += changed
            result.append("%.0f -> %.0f | %d | %d | %.4f\n".format(shifts123[i], shifts123[i + 1], unchanged, changed, ratio))
        }
        val overallPersistence123 = if (totalTransitions123 > 0) totalUnchanged123.toDouble() / totalTransitions123 else 0.0
        val changePersistence123 = if (totalTransitions123 > 0) totalChanged123.toDouble() / totalTransitions123 else 0.0
        result.append("\nAggregate adjacent-scenario assignment persistence: %.4f\n".format(overallPersistence123))
        result.append("Aggregate adjacent-scenario change proportion: %.4f\n".format(changePersistence123))
        val transitionFrequency123 = Array(5) { IntArray(5) }
        (0 until shifts123.size - 1).forEach { i ->
            scenarioBands123[i].indices.forEach { j -> transitionFrequency123[scenarioBands123[i][j]][scenarioBands123[i + 1][j]]++ }
        }
        result.append("\nAdjacent-scenario transition frequency matrix (rows=from; columns=to):\n")
        result.append("Band | " + (1..5).joinToString(" | ") { "B$it" } + "\n")
        for (row in 0..4) result.append("B${row + 1} | " + transitionFrequency123[row].joinToString(" | ") + "\n")
        val scenarioProfileAgreement123 = shifts123.indices.map { i ->
            val profile = IntArray(5)
            scenarioBands123[i].forEach { profile[it]++ }
            profile
        }
        val profileDeviation123 = scenarioProfileAgreement123.first().indices.sumOf { band ->
            scenarioProfileAgreement123.drop(1).sumOf { kotlin.math.abs(it[band] - scenarioProfileAgreement123.first()[band]) }
        }
        result.append("Total band-population deviation from baseline across shifts: $profileDeviation123\n")
        result.append("Persistence summary: ")
        result.append(if (overallPersistence123 >= 0.80) "band assignments show high agreement across adjacent boundary-shift scenarios.\n" else "assignment changes are present across adjacent boundary-shift scenarios.\n")
        result.append("This descriptive sensitivity measure does not represent time-based persistence, causal change, or predictive/statistical validation.\n")
    }

fun appendStep124TransitionPatternDistribution(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 124 - TRANSITION PATTERN DISTRIBUTION & FREQUENCY PROFILE\n")
        result.append("=============================\n\n")
        val gaps124 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb).toDouble() else null
        }
        if (gaps124.isEmpty()) {
            result.append("No valid cross-shell gap observations available.\n")
            result.append("Transition pattern distribution unavailable.\n")
            return
        }
        val maxGap124 = gaps124.maxOrNull() ?: 0.0
        val normalized124 = gaps124.map { if (maxGap124 > 0.0) it / maxGap124 * 100.0 else 0.0 }
        val shifts124 = listOf(0.0, 5.0, 10.0, 15.0, 20.0)
        fun band124(value: Double, shift: Double): Int {
            val bounds = listOf(20.0 + shift, 40.0 + shift, 60.0 + shift, 80.0 + shift).map { it.coerceAtMost(100.0) }
            val ix = bounds.indexOfFirst { value <= it }
            return if (ix < 0) 4 else ix
        }
        val scenarios124 = shifts124.map { shift -> normalized124.map { band124(it, shift) } }
        val freq124 = Array(5) { IntArray(5) }
        (0 until shifts124.size - 1).forEach { scenario ->
            scenarios124[scenario].indices.forEach { item ->
                freq124[scenarios124[scenario][item]][scenarios124[scenario + 1][item]]++
            }
        }
        val transitions124 = mutableListOf<Pair<Pair<Int, Int>, Int>>()
        for (from in 0..4) for (dest in 0..4) {
            if (freq124[from][dest] > 0) transitions124.add(Pair(from, dest) to freq124[from][dest])
        }
        val total124 = freq124.sumOf { row -> row.sum() }
        val distinct124 = transitions124.size
        val ranked124 = transitions124.sortedByDescending { it.second }
        result.append("Transition frequency matrix (rows=from band; columns=to band):\n")
        result.append("Band | " + (1..5).joinToString(" | ") { "B$it" } + "\n")
        for (row in 0..4) result.append("B${row + 1} | " + freq124[row].joinToString(" | ") + "\n")
        result.append("\nObserved transition events: $total124\n")
        result.append("Distinct transition patterns: $distinct124 / 25\n")
        if (ranked124.isNotEmpty()) {
            val most = ranked124.first()
            result.append("Most frequent transition: B${most.first.first + 1} -> B${most.first.second + 1} (${most.second} events)\n")
            val topShare124 = if (total124 > 0) most.second.toDouble() / total124 else 0.0
            result.append("Most frequent transition share: %.4f\n".format(topShare124))
            val rare124 = ranked124.filter { it.second == 1 }
            result.append("Single-occurrence transition patterns: ${rare124.size}\n")
            result.append("Rarity profile: ")
            result.append(if (rare124.isEmpty()) "no observed pattern occurred only once in this scenario set.\n" else "${rare124.size} pattern(s) occurred once in this scenario set.\n")
            val countBands124 = listOf(1, 2, 3, 4, 5).map { threshold -> ranked124.count { it.second >= threshold } }
            result.append("Transition frequency bands (patterns occurring at least 1/2/3/4/5 times): ${countBands124.joinToString(" / ")}\n")
            val concentration124 = if (total124 > 0) ranked124.take(3).sumOf { it.second }.toDouble() / total124 else 0.0
            result.append("Top-3 pattern concentration: %.4f\n".format(concentration124))
        }
        result.append("Distribution summary: frequencies describe observed transitions across the boundary-shift scenarios only; they are not time-series events or evidence of predictive validity.\n")
    }

fun appendStep125TransitionPatternConcentration(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 125 - TRANSITION PATTERN CONCENTRATION & DOMINANCE ANALYSIS\n")
        result.append("=============================\n\n")
        val gaps125 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb).toDouble() else null
        }
        if (gaps125.isEmpty()) {
            result.append("No valid cross-shell gap observations available.\n")
            result.append("Transition concentration profile unavailable.\n")
            return
        }
        val maxGap125 = gaps125.maxOrNull() ?: 0.0
        val normalized125 = gaps125.map { if (maxGap125 > 0.0) it / maxGap125 * 100.0 else 0.0 }
        val shifts125 = listOf(0.0, 5.0, 10.0, 15.0, 20.0)
        fun band125(value: Double, shift: Double): Int {
            val bounds = listOf(20.0 + shift, 40.0 + shift, 60.0 + shift, 80.0 + shift).map { it.coerceAtMost(100.0) }
            val idx = bounds.indexOfFirst { value <= it }
            return if (idx < 0) 4 else idx
        }
        val scenarios125 = shifts125.map { shift -> normalized125.map { band125(it, shift) } }
        val freq125 = Array(5) { IntArray(5) }
        (0 until shifts125.size - 1).forEach { scenario ->
            scenarios125[scenario].indices.forEach { item ->
                freq125[scenarios125[scenario][item]][scenarios125[scenario + 1][item]]++
            }
        }
        val counts125 = freq125.flatMap { row -> row.toList() }.filter { it > 0 }
        val total125 = counts125.sum()
        if (total125 == 0) {
            result.append("No transition events counted.\n")
            return
        }
        val sorted125 = counts125.sortedDescending()
        val shares125 = counts125.map { it.toDouble() / total125 }
        val hhi125 = shares125.sumOf { it * it }
        val entropy125 = -shares125.sumOf { if (it > 0.0) it * kotlin.math.ln(it) else 0.0 }
        val maxEntropy125 = if (shares125.size > 1) kotlin.math.ln(shares125.size.toDouble()) else 0.0
        val normalizedEntropy125 = if (maxEntropy125 > 0.0) entropy125 / maxEntropy125 else 0.0
        val dominant125 = freq125.indices.flatMap { from -> freq125[from].indices.map { to -> Pair(from to to, freq125[from][to]) } }.filter { it.second > 0 }.maxByOrNull { it.second }
        result.append("Observed transition events: $total125\n")
        result.append("Distinct observed patterns: ${counts125.size} / 25\n")
        if (dominant125 != null) {
            result.append("Dominant pattern: B${dominant125.first.first + 1} -> B${dominant125.first.second + 1} (${dominant125.second} events)\n")
            result.append("Dominant-pattern share: %.4f\n".format(dominant125.second.toDouble() / total125))
        }
        result.append("Top-3 pattern share: %.4f\n".format(sorted125.take(3).sum().toDouble() / total125))
        result.append("Pattern concentration (HHI): %.4f\n".format(hhi125))
        result.append("Pattern entropy: %.4f\n".format(entropy125))
        result.append("Normalized pattern entropy: %.4f\n".format(normalizedEntropy125))
        result.append("Diversity summary: ")
        result.append(if (normalizedEntropy125 >= 0.75) "observed patterns are relatively distributed across categories in this scenario set.\n" else "frequency is comparatively concentrated among the observed transition patterns.\n")
        result.append("These descriptive measures reflect the constructed boundary-shift scenarios only; they do not establish time-series behavior, causal effects, or predictive validity.\n")
    }

fun appendStep126TransitionPatternAssociation(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 126 - TRANSITION PATTERN ASSOCIATION & CONDITIONAL PROFILE\n")
        result.append("=============================\n\n")
        val gaps126 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb).toDouble() else null
        }
        if (gaps126.isEmpty()) {
            result.append("No valid cross-shell gap observations available.\n")
            result.append("Conditional transition association profile unavailable.\n")
            return
        }
        val maxGap126 = gaps126.maxOrNull() ?: 0.0
        val normalized126 = gaps126.map { if (maxGap126 > 0.0) it / maxGap126 * 100.0 else 0.0 }
        val shifts126 = listOf(0.0, 5.0, 10.0, 15.0, 20.0)
        fun band126(value: Double, shift: Double): Int {
            val bounds = listOf(20.0 + shift, 40.0 + shift, 60.0 + shift, 80.0 + shift).map { it.coerceAtMost(100.0) }
            val index = bounds.indexOfFirst { value <= it }
            return if (index < 0) 4 else index
        }
        val scenarios126 = shifts126.map { shift -> normalized126.map { band126(it, shift) } }
        val matrix126 = Array(5) { IntArray(5) }
        (0 until shifts126.size - 1).forEach { scenario ->
            scenarios126[scenario].indices.forEach { item ->
                matrix126[scenarios126[scenario][item]][scenarios126[scenario + 1][item]]++
            }
        }
        val total126 = matrix126.sumOf { row -> row.sum() }
        if (total126 <= 0) {
            result.append("No conditional transition events counted.\n")
            return
        }
        result.append("Association matrix counts (source band rows -> destination band columns):\n")
        matrix126.indices.forEach { row ->
            result.append("B${row + 1}: ")
            result.append(matrix126[row].joinToString("  "))
            result.append("\n")
        }
        var diagonal126 = 0
        matrix126.indices.forEach { diagonal126 += matrix126[it][it] }
        result.append("Total adjacent-scenario transition events: $total126\n")
        result.append("Same-band retention share: %.4f\n".format(diagonal126.toDouble() / total126))
        matrix126.indices.forEach { row ->
            val rowTotal = matrix126[row].sum()
            if (rowTotal > 0) {
                val dominantCol = matrix126[row].indices.maxByOrNull { matrix126[row][it] } ?: 0
                result.append("B${row + 1} conditional dominant destination: B${dominantCol + 1} ")
                result.append("(row share %.4f; %d/%d)\n".format(matrix126[row][dominantCol].toDouble() / rowTotal, matrix126[row][dominantCol], rowTotal))
            } else {
                result.append("B${row + 1} conditional destination: no events\n")
            }
        }
        result.append("This conditional association profile is descriptive of constructed boundary-shift scenarios; it does not establish causal relationships or predictive validity.\n")
    }

fun appendStep127AssociationEntropyAndStrength(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 127 - ASSOCIATION ENTROPY & STRENGTH PROFILE\n")
        result.append("=============================\n\n")
        val gaps127 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb).toDouble() else null
        }
        if (gaps127.isEmpty()) {
            result.append("No valid cross-shell gap observations available.\n")
            result.append("Association entropy and strength profile unavailable.\n")
            return
        }
        val maxGap127 = gaps127.maxOrNull() ?: 0.0
        val normalized127 = gaps127.map { if (maxGap127 > 0.0) it / maxGap127 * 100.0 else 0.0 }
        val shifts127 = listOf(0.0, 5.0, 10.0, 15.0, 20.0)
        fun band127(value: Double, shift: Double): Int {
            val bounds = listOf(20.0 + shift, 40.0 + shift, 60.0 + shift, 80.0 + shift).map { it.coerceAtMost(100.0) }
            val index = bounds.indexOfFirst { value <= it }
            return if (index < 0) 4 else index
        }
        val scenarios127 = shifts127.map { shift -> normalized127.map { band127(it, shift) } }
        val matrix127 = Array(5) { IntArray(5) }
        (0 until shifts127.size - 1).forEach { scenario ->
            scenarios127[scenario].indices.forEach { item ->
                matrix127[scenarios127[scenario][item]][scenarios127[scenario + 1][item]]++
            }
        }
        val total127 = matrix127.sumOf { row -> row.sum() }
        if (total127 <= 0) {
            result.append("No adjacent-scenario association events counted.\n")
            return
        }
        val rowTotals127 = matrix127.map { it.sum() }
        val colTotals127 = IntArray(5) { col -> matrix127.sumOf { row -> row[col] } }
        fun entropy127(probabilities: List<Double>): Double = probabilities.filter { it > 0.0 }.sumOf { -it * kotlin.math.ln(it) }
        val maxEntropy127 = kotlin.math.ln(5.0)
        var weightedRowEntropy127 = 0.0
        result.append("Row-wise conditional entropy (natural-log units):\n")
        matrix127.indices.forEach { row ->
            val rowTotal = rowTotals127[row]
            if (rowTotal > 0) {
                val probs = matrix127[row].map { it.toDouble() / rowTotal }
                val h = entropy127(probs)
                weightedRowEntropy127 += rowTotal.toDouble() / total127 * h
                result.append("B${row + 1}: %.4f (normalized %.4f)\n".format(h, if (maxEntropy127 > 0) h / maxEntropy127 else 0.0))
            } else result.append("B${row + 1}: no events\n")
        }
        val sourceProb127 = rowTotals127.map { it.toDouble() / total127 }
        val destinationProb127 = colTotals127.map { it.toDouble() / total127 }
        val sourceEntropy127 = entropy127(sourceProb127)
        val destinationEntropy127 = entropy127(destinationProb127)
        val jointEntropy127 = entropy127(matrix127.flatMap { row -> row.map { it.toDouble() / total127 } })
        val association127 = (sourceEntropy127 + destinationEntropy127 - jointEntropy127).coerceAtLeast(0.0)
        val normalizedAssociation127 = if (minOf(sourceEntropy127, destinationEntropy127) > 0.0) association127 / minOf(sourceEntropy127, destinationEntropy127) else 0.0
        result.append("Weighted conditional entropy: %.4f\n".format(weightedRowEntropy127))
        result.append("Source-band entropy: %.4f\n".format(sourceEntropy127))
        result.append("Destination-band entropy: %.4f\n".format(destinationEntropy127))
        result.append("Descriptive association information: %.4f\n".format(association127))
        result.append("Normalized association indicator: %.4f\n".format(normalizedAssociation127.coerceIn(0.0, 1.0)))
        result.append("These entropy and association indicators summarize constructed boundary-shift transitions only; they do not establish causal relationships or predictive validity.\n")
    }

fun appendStep128AssociationBalanceAndReciprocity(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 128 - ASSOCIATION BALANCE & RECIPROCITY PROFILE\n")
        result.append("=============================\n\n")
        val gaps128 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb).toDouble() else null
        }
        if (gaps128.isEmpty()) {
            result.append("No valid cross-shell gap observations available.\n")
            result.append("Association balance and reciprocity profile unavailable.\n")
            return
        }
        val maxGap128 = gaps128.maxOrNull() ?: 0.0
        val normalized128 = gaps128.map { if (maxGap128 > 0.0) it / maxGap128 * 100.0 else 0.0 }
        val shifts128 = listOf(0.0, 5.0, 10.0, 15.0, 20.0)
        fun band128(value: Double, shift: Double): Int {
            val bounds = listOf(20.0 + shift, 40.0 + shift, 60.0 + shift, 80.0 + shift).map { it.coerceAtMost(100.0) }
            val index = bounds.indexOfFirst { value <= it }
            return if (index < 0) 4 else index
        }
        val scenarios128 = shifts128.map { shift -> normalized128.map { band128(it, shift) } }
        val matrix128 = Array(5) { IntArray(5) }
        (0 until shifts128.size - 1).forEach { scenario ->
            scenarios128[scenario].indices.forEach { item ->
                matrix128[scenarios128[scenario][item]][scenarios128[scenario + 1][item]]++
            }
        }
        val total128 = matrix128.sumOf { row -> row.sum() }
        if (total128 <= 0) {
            result.append("No adjacent-scenario association events counted.\n")
            return
        }
        val rowTotals128 = matrix128.map { row -> row.sum() }
        val colTotals128 = IntArray(5) { col -> matrix128.sumOf { row -> row[col] } }
        val diagonal128 = matrix128.indices.sumOf { matrix128[it][it] }
        val diagonalShare128 = diagonal128.toDouble() / total128
        var reciprocalPairs128 = 0
        var reciprocalMass128 = 0
        matrix128.indices.forEach { i ->
            (i + 1 until matrix128.size).forEach { j ->
                val pairMass = minOf(matrix128[i][j], matrix128[j][i])
                if (pairMass > 0) reciprocalPairs128++
                reciprocalMass128 += pairMass
            }
        }
        val imbalance128 = rowTotals128.indices.map { i -> kotlin.math.abs(rowTotals128[i] - colTotals128[i]) }.sum().toDouble() / (2.0 * total128)
        result.append("Adjacent-scenario transition matrix (rows B1-B5; columns B1-B5):\n")
        matrix128.forEachIndexed { row, values ->
            result.append("B${row + 1}: ")
            result.append(values.joinToString(" "))
            result.append("\n")
        }
        result.append("Diagonal retention count: %d/%d (share %.4f)\n".format(diagonal128, total128, diagonalShare128))
        result.append("Reciprocal nonzero band-pair count: %d\n".format(reciprocalPairs128))
        result.append("Reciprocal transition mass (paired minimum counts): %d\n".format(reciprocalMass128))
        result.append("Source-destination marginal imbalance indicator: %.4f\n".format(imbalance128.coerceIn(0.0, 1.0)))
        result.append("Row totals: %s\n".format(rowTotals128.joinToString(" ")))
        result.append("Column totals: %s\n".format(colTotals128.joinToString(" ")))
        result.append("These balance and reciprocity metrics describe constructed boundary-shift scenarios only; they do not establish causal relationships or predictive validity.\n")
    }

fun appendStep129DirectionalAssociationAsymmetry(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 129: Directional Association Asymmetry Profile ---\n")
        val gaps129 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb).toDouble() else null
        }
        if (gaps129.isEmpty()) {
            result.append("No valid cross-shell gap observations available.\n")
            result.append("Directional asymmetry profile unavailable.\n")
            return
        }
        val maxGap129 = gaps129.maxOrNull() ?: 0.0
        val norm129 = gaps129.map { if (maxGap129 > 0.0) it / maxGap129 * 100.0 else 0.0 }
        val shifts129 = listOf(0.0, 5.0, 10.0, 15.0, 20.0)
        fun band129(value: Double, shift: Double): Int {
            val bounds = listOf(20.0 + shift, 40.0 + shift, 60.0 + shift, 80.0 + shift).map { it.coerceAtMost(100.0) }
            val ix = bounds.indexOfFirst { value <= it }
            return if (ix < 0) 4 else ix
        }
        val scenarios129 = shifts129.map { sh -> norm129.map { band129(it, sh) } }
        val matrix129 = Array(5) { IntArray(5) }
        (0 until shifts129.size - 1).forEach { sc ->
            scenarios129[sc].indices.forEach { ix ->
                matrix129[scenarios129[sc][ix]][scenarios129[sc + 1][ix]]++
            }
        }
        val total129 = matrix129.sumOf { row -> row.sum() }
        if (total129 == 0) {
            result.append("No adjacent-scenario transition observations counted.\n")
            return
        }
        var forwardMass129 = 0
        var reverseMass129 = 0
        var upward129 = 0
        var downward129 = 0
        matrix129.indices.forEach { i ->
            (i + 1 until matrix129.size).forEach { j ->
                forwardMass129 += matrix129[i][j]
                reverseMass129 += matrix129[j][i]
                upward129 += matrix129[i][j]
                downward129 += matrix129[j][i]
            }
        }
        val signed129 = (upward129 - downward129).toDouble() / total129
        val absolute129 = (upward129 + downward129).toDouble() / total129
        val net129 = signed129.coerceIn(-1.0, 1.0)
        val dominance129 = if (upward129 + downward129 > 0)
            maxOf(upward129, downward129).toDouble() / (upward129 + downward129) else 0.0
        result.append("Upward band transitions (higher destination band): %d\n".format(upward129))
        result.append("Downward band transitions (lower destination band): %d\n".format(downward129))
        result.append("Signed directional balance indicator: %.4f\n".format(net129))
        result.append("Directional movement share: %.4f\n".format(absolute129.coerceIn(0.0, 1.0)))
        result.append("Dominant direction share among off-diagonal transitions: %.4f\n".format(dominance129))
        result.append("These indicators describe constructed adjacent boundary-shift scenarios only; they do not establish causality or predictive validity.\n")
    }

fun appendStep130DirectionalMagnitudeProfile(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 130: Directional Transition Magnitude Profile ---\n")
        val gaps130 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb).toDouble() else null
        }
        if (gaps130.isEmpty()) {
            result.append("No valid cross-shell gap observations available.\n")
            result.append("Directional magnitude profile unavailable.\n")
            return
        }
        val maxGap130 = gaps130.maxOrNull() ?: 0.0
        val normalized130 = gaps130.map { if (maxGap130 > 0.0) it / maxGap130 * 100.0 else 0.0 }
        val shifts130 = listOf(0.0, 5.0, 10.0, 15.0, 20.0)
        fun band130(value: Double, shift: Double): Int {
            val boundaries = listOf(20.0 + shift, 40.0 + shift, 60.0 + shift, 80.0 + shift).map { it.coerceAtMost(100.0) }
            val found = boundaries.indexOfFirst { value <= it }
            return if (found < 0) 4 else found
        }
        val scenarios130 = shifts130.map { shift -> normalized130.map { band130(it, shift) } }
        val moves130 = mutableListOf<Int>()
        (0 until shifts130.size - 1).forEach { scenarioIndex ->
            scenarios130[scenarioIndex].indices.forEach { observationIndex ->
                moves130.add(scenarios130[scenarioIndex + 1][observationIndex] - scenarios130[scenarioIndex][observationIndex])
            }
        }
        if (moves130.isEmpty()) {
            result.append("No adjacent-scenario movement observations counted.\n")
            return
        }
        val total130 = moves130.size
        val upward130 = moves130.count { it > 0 }
        val downward130 = moves130.count { it < 0 }
        val stationary130 = moves130.count { it == 0 }
        val net130 = moves130.sum().toDouble() / total130
        val meanAbs130 = moves130.sumOf { kotlin.math.abs(it) }.toDouble() / total130
        val maxAbs130 = moves130.maxOf { kotlin.math.abs(it) }
        result.append("Adjacent-scenario movement observations: %d\n".format(total130))
        result.append("Upward movement count: %d\n".format(upward130))
        result.append("Downward movement count: %d\n".format(downward130))
        result.append("Stationary movement count: %d\n".format(stationary130))
        result.append("Mean signed band-step movement: %.4f\n".format(net130))
        result.append("Mean absolute band-step movement: %.4f\n".format(meanAbs130))
        result.append("Maximum absolute band-step movement: %d\n".format(maxAbs130))
        result.append("These descriptive measures summarize adjacent boundary-shift scenarios only; they do not establish predictive validity or causality.\n")
    }

fun appendStep131ScenarioBandPersistence(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 131: Scenario Band Persistence Profile ---\n")
        val gaps131 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb).toDouble() else null
        }
        if (gaps131.isEmpty()) {
            result.append("No valid cross-shell gap observations available.\n")
            result.append("Scenario persistence profile unavailable.\n")
            return
        }
        val maxGap131 = gaps131.maxOrNull() ?: 0.0
        val normalized131 = gaps131.map { if (maxGap131 > 0.0) it / maxGap131 * 100.0 else 0.0 }
        val shifts131 = listOf(0.0, 5.0, 10.0, 15.0, 20.0)
        fun band131(value: Double, shift: Double): Int {
            val boundaries = listOf(20.0 + shift, 40.0 + shift, 60.0 + shift, 80.0 + shift).map { it.coerceAtMost(100.0) }
            val found = boundaries.indexOfFirst { value <= it }
            return if (found < 0) 4 else found
        }
        val scenarioBands131 = shifts131.map { shift -> normalized131.map { band131(it, shift) } }
        val observations131 = normalized131.indices
        val persistent131 = observations131.count { index -> scenarioBands131.map { it[index] }.distinct().size == 1 }
        val total131 = observations131.count()
        val stability131 = if (total131 > 0) persistent131.toDouble() / total131 * 100.0 else 0.0
        val adjacentSame131 = mutableListOf<Boolean>()
        for (i in 0 until scenarioBands131.size - 1) {
            for (j in observations131) adjacentSame131.add(scenarioBands131[i][j] == scenarioBands131[i + 1][j])
        }
        val adjacentRate131 = if (adjacentSame131.isNotEmpty()) adjacentSame131.count { it }.toDouble() / adjacentSame131.size * 100.0 else 0.0
        result.append("Cross-shell observations assessed: %d\n".format(total131))
        result.append("Bands unchanged across all five scenarios: %d\n".format(persistent131))
        result.append("Five-scenario persistence rate: %.2f%%\n".format(stability131))
        result.append("Adjacent-scenario band retention rate: %.2f%%\n".format(adjacentRate131))
        result.append("This is a descriptive robustness profile for the selected boundary-shift scenarios; it is not predictive or causal validation.\n")
    }

fun appendStep132ScenarioBandSpread(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 132: Scenario Band Spread Profile ---\n")
        val gaps132 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb).toDouble() else null
        }
        if (gaps132.isEmpty()) {
            result.append("Scenario band spread profile unavailable.\n")
            return
        }
        val maxGap132 = gaps132.maxOrNull() ?: 0.0
        val normalized132 = gaps132.map { if (maxGap132 > 0.0) it / maxGap132 * 100.0 else 0.0 }
        val shifts132 = listOf(0.0, 5.0, 10.0, 15.0, 20.0)
        fun band132(value: Double, shift: Double): Int {
            val boundaries = listOf(20.0 + shift, 40.0 + shift, 60.0 + shift, 80.0 + shift).map { it.coerceAtMost(100.0) }
            val found = boundaries.indexOfFirst { value <= it }
            return if (found < 0) 4 else found
        }
        val scenarioBands132 = shifts132.map { shift -> normalized132.map { band132(it, shift) } }
        val spread132 = normalized132.indices.map { idx ->
            val bands = scenarioBands132.map { it[idx] }
            (bands.maxOrNull() ?: 0) - (bands.minOrNull() ?: 0)
        }
        val zeroSpread132 = spread132.count { it == 0 }
        val meanSpread132 = spread132.average()
        val maxSpread132 = spread132.maxOrNull() ?: 0
        val spreadGroups132 = spread132.groupingBy { it }.eachCount().toSortedMap()
        result.append("Observations assessed: %d\n".format(spread132.size))
        result.append("Zero band-spread observations: %d (%.2f%%)\n".format(zeroSpread132, zeroSpread132.toDouble() / spread132.size * 100.0))
        result.append("Mean band spread across five scenarios: %.4f\n".format(meanSpread132))
        result.append("Maximum band spread: %d\n".format(maxSpread132))
        result.append("Spread distribution (spread : count): %s\n".format(spreadGroups132.entries.joinToString(", ") { "${it.key}:${it.value}" }))
        result.append("This is a descriptive sensitivity summary of the selected boundary shifts, not predictive or causal validation.\n")
    }

fun appendStep133RobustnessTierSummary(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 133: Robustness Tier Summary ---\n")
        val gaps133 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb).toDouble() else null
        }
        if (gaps133.isEmpty()) {
            result.append("Robustness tier summary unavailable: no valid observations.\n")
            return
        }
        val maxGap133 = gaps133.maxOrNull() ?: 0.0
        val normalized133 = gaps133.map { if (maxGap133 > 0.0) it / maxGap133 * 100.0 else 0.0 }
        val shifts133 = listOf(0.0, 5.0, 10.0, 15.0, 20.0)
        fun band133(value: Double, shift: Double): Int {
            val boundaries = listOf(20.0 + shift, 40.0 + shift, 60.0 + shift, 80.0 + shift).map { it.coerceAtMost(100.0) }
            val found = boundaries.indexOfFirst { value <= it }
            return if (found < 0) 4 else found
        }
        val scenarioBands133 = shifts133.map { shift -> normalized133.map { band133(it, shift) } }
        val spreads133 = normalized133.indices.map { idx ->
            val bands = scenarioBands133.map { it[idx] }
            (bands.maxOrNull() ?: 0) - (bands.minOrNull() ?: 0)
        }
        val tierCounts133 = mapOf(
            "Robust (spread 0)" to spreads133.count { it == 0 },
            "Low variation (spread 1)" to spreads133.count { it == 1 },
            "Moderate variation (spread 2)" to spreads133.count { it == 2 },
            "High variation (spread 3+)" to spreads133.count { it >= 3 }
        )
        result.append("Observations classified: %d\n".format(spreads133.size))
        tierCounts133.forEach { (label, count) ->
            result.append("%s: %d (%.2f%%)\n".format(label, count, count.toDouble() / spreads133.size * 100.0))
        }
        result.append("Tiering is a descriptive grouping of scenario band sensitivity, not predictive, causal, or scientific validation.\n")
    }

fun appendStep134RobustnessIndex(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 134: Descriptive Robustness Index ---\n")
        val gaps134 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb).toDouble() else null
        }
        if (gaps134.isEmpty()) {
            result.append("Robustness index unavailable: no valid observations.\n")
            return
        }
        val maxGap134 = gaps134.maxOrNull() ?: 0.0
        val normalized134 = gaps134.map { if (maxGap134 > 0.0) it / maxGap134 * 100.0 else 0.0 }
        val shifts134 = listOf(0.0, 5.0, 10.0, 15.0, 20.0)
        fun band134(value: Double, shift: Double): Int {
            val boundaries = listOf(20.0 + shift, 40.0 + shift, 60.0 + shift, 80.0 + shift)
                .map { it.coerceAtMost(100.0) }
            val found = boundaries.indexOfFirst { value <= it }
            return if (found < 0) 4 else found
        }
        val scenarioBands134 = shifts134.map { shift -> normalized134.map { band134(it, shift) } }
        val indexValues134 = normalized134.indices.map { idx ->
            val bands = scenarioBands134.map { it[idx] }
            val spread = (bands.maxOrNull() ?: 0) - (bands.minOrNull() ?: 0)
            (100.0 - spread * 25.0).coerceIn(0.0, 100.0)
        }
        val distribution134 = indexValues134.groupingBy { it.toInt() }.eachCount().toSortedMap()
        result.append("Observations scored: %d\n".format(indexValues134.size))
        result.append("Mean descriptive robustness index: %.2f / 100\n".format(indexValues134.average()))
        result.append("Minimum index: %.2f\n".format(indexValues134.minOrNull() ?: 0.0))
        result.append("Maximum index: %.2f\n".format(indexValues134.maxOrNull() ?: 0.0))
        result.append("Index distribution (score : count): %s\n".format(distribution134.entries.joinToString(", ") { "${it.key}:${it.value}" }))
        result.append("Index is a descriptive encoding of band spread under the selected scenarios, not a predictive or scientifically validated score.\n")
    }

fun appendStep135RobustnessAudit(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 135: Robustness Audit Distribution ---\n")
        val gaps135 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb).toDouble() else null
        }
        if (gaps135.isEmpty()) {
            result.append("Audit unavailable: no valid observations.\n")
            return
        }
        val maxGap135 = gaps135.maxOrNull() ?: 0.0
        val normalized135 = gaps135.map { if (maxGap135 > 0.0) it / maxGap135 * 100.0 else 0.0 }
        val shifts135 = listOf(0.0, 5.0, 10.0, 15.0, 20.0)
        fun band135(value: Double, shift: Double): Int {
            val boundaries = listOf(20.0 + shift, 40.0 + shift, 60.0 + shift, 80.0 + shift).map { it.coerceAtMost(100.0) }
            val found = boundaries.indexOfFirst { value <= it }
            return if (found < 0) 4 else found
        }
        val scenarioBands135 = shifts135.map { shift -> normalized135.map { band135(it, shift) } }
        val auditScores135 = normalized135.indices.map { idx ->
            val bands = scenarioBands135.map { it[idx] }
            val spread = (bands.maxOrNull() ?: 0) - (bands.minOrNull() ?: 0)
            (100.0 - spread * 25.0).coerceIn(0.0, 100.0)
        }
        val tiers135 = listOf("High consistency (100)" to { v: Double -> v == 100.0 },
            "Moderate consistency (75)" to { v: Double -> v == 75.0 },
            "Lower consistency (50 or less)" to { v: Double -> v <= 50.0 })
        result.append("Audit observations: %d\n".format(auditScores135.size))
        tiers135.forEach { (label, predicate) ->
            val count = auditScores135.count(predicate)
            result.append("%s: %d (%.2f%%)\n".format(label, count, count.toDouble() / auditScores135.size * 100.0))
        }
        result.append("Audit summarizes score consistency under the selected boundary-shift scenarios; it is descriptive and not predictive or validation evidence.\n")
    }

fun appendStep136GapQuantileProfile(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 136: Gap Quantile Profile ---\n")
        val values136 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb).toDouble() else null
        }.sorted()
        if (values136.isEmpty()) {
            result.append("Quantile profile unavailable: no valid observations.\n")
            return
        }
        fun quantile136(p: Double): Double {
            val pos = (values136.size - 1) * p
            val lower = pos.toInt()
            val upper = kotlin.math.ceil(pos).toInt()
            if (lower == upper) return values136[lower]
            val fraction = pos - lower
            return values136[lower] * (1.0 - fraction) + values136[upper] * fraction
        }
        result.append("Valid observations: %d\n".format(values136.size))
        result.append("Minimum gap: %.2f\n".format(values136.first()))
        result.append("Q1 (25th percentile): %.2f\n".format(quantile136(0.25)))
        result.append("Median (50th percentile): %.2f\n".format(quantile136(0.50)))
        result.append("Q3 (75th percentile): %.2f\n".format(quantile136(0.75)))
        result.append("Maximum gap: %.2f\n".format(values136.last()))
        result.append("Interquartile range (Q3-Q1): %.2f\n".format(quantile136(0.75) - quantile136(0.25)))
        result.append("Quantiles describe the distribution of absolute score gaps; they do not imply significance, prediction, or causal interpretation.\n")
    }

fun appendStep137GapIqrOutlierSummary(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 137: Gap IQR Outlier Summary ---\n")
        val gaps137 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb).toDouble() else null
        }.sorted()
        if (gaps137.isEmpty()) {
            result.append("IQR outlier summary unavailable: no valid observations.\n")
            return
        }
        fun quantile137(p: Double): Double {
            val pos = (gaps137.size - 1) * p
            val lower = pos.toInt()
            val upper = kotlin.math.ceil(pos).toInt()
            if (lower == upper) return gaps137[lower]
            val fraction = pos - lower
            return gaps137[lower] * (1.0 - fraction) + gaps137[upper] * fraction
        }
        val q1 = quantile137(0.25)
        val q3 = quantile137(0.75)
        val iqr = q3 - q1
        val lowerFence = q1 - 1.5 * iqr
        val upperFence = q3 + 1.5 * iqr
        val lowerCount = gaps137.count { it < lowerFence }
        val upperCount = gaps137.count { it > upperFence }
        result.append("Valid observations: %d\n".format(gaps137.size))
        result.append("Q1: %.2f | Q3: %.2f | IQR: %.2f\n".format(q1, q3, iqr))
        result.append("Lower Tukey fence: %.2f\n".format(lowerFence))
        result.append("Upper Tukey fence: %.2f\n".format(upperFence))
        result.append("Below lower fence: %d\n".format(lowerCount))
        result.append("Above upper fence: %d\n".format(upperCount))
        result.append("IQR-flagged observations: %d (%.2f%%)\n".format(lowerCount + upperCount, (lowerCount + upperCount) * 100.0 / gaps137.size))
        result.append("Tukey fences are descriptive flags for unusually distant gap values, not evidence of error, significance, or prediction.\n")
    }

fun appendStep138GapOutlierDetail(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 138: Gap Outlier Detail ---\n")
        val observations138 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) Triple(a, b, kotlin.math.abs(sa - sb).toDouble()) else null
        }.sortedBy { it.third }
        if (observations138.isEmpty()) {
            result.append("Outlier detail unavailable: no valid observations.\n")
            return
        }
        val gaps = observations138.map { it.third }
        fun quantile138(p: Double): Double {
            val pos = (gaps.size - 1) * p
            val lower = pos.toInt()
            val upper = kotlin.math.ceil(pos).toInt()
            if (lower == upper) return gaps[lower]
            val fraction = pos - lower
            return gaps[lower] * (1.0 - fraction) + gaps[upper] * fraction
        }
        val q1 = quantile138(0.25)
        val q3 = quantile138(0.75)
        val upperFence = q3 + 1.5 * (q3 - q1)
        val flagged = observations138.filter { it.third > upperFence }
        result.append("Valid edges: %d\n".format(observations138.size))
        result.append("Upper fence: %.2f\n".format(upperFence))
        result.append("High-gap flagged edges: %d\n".format(flagged.size))
        if (flagged.isEmpty()) {
            result.append("No edges exceeded the upper Tukey fence.\n")
        } else {
            flagged.forEach { (a, b, gap) ->
                result.append("%s ↔ %s | gap %.2f\n".format(a, b, gap))
            }
        }
        result.append("These are descriptive high-gap flags only; they are not predictions or evidence of astrological effect.\n")
    }

fun appendStep139GapBandFrequency(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 139: Gap Band Frequency Profile ---\n")
        val gaps139 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb) else null
        }
        if (gaps139.isEmpty()) {
            result.append("Gap-band frequency unavailable: no valid observations.\n")
            return
        }
        val bands139 = listOf("0–5", "6–10", "11–15", "16–20", "21+")
        val counts139 = listOf(
            gaps139.count { it in 0..5 },
            gaps139.count { it in 6..10 },
            gaps139.count { it in 11..15 },
            gaps139.count { it in 16..20 },
            gaps139.count { it >= 21 }
        )
        result.append("Valid observations: %d\n".format(gaps139.size))
        bands139.forEachIndexed { index, band ->
            val count = counts139[index]
            result.append("Gap %s: %d (%.2f%%)\n".format(band, count, count * 100.0 / gaps139.size))
        }
        result.append("Bands summarize absolute score-gap frequency descriptively; they do not imply significance or prediction.\n")
    }

fun appendStep140GapBandConcentration(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 140: Gap Band Concentration Summary ---\n")
        val gaps140 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb) else null
        }
        if (gaps140.isEmpty()) {
            result.append("Gap-band concentration unavailable: no valid observations.\n")
            return
        }
        val bands140 = listOf("0–5", "6–10", "11–15", "16–20", "21+")
        val counts140 = listOf(
            gaps140.count { it in 0..5 },
            gaps140.count { it in 6..10 },
            gaps140.count { it in 11..15 },
            gaps140.count { it in 16..20 },
            gaps140.count { it >= 21 }
        )
        val total140 = counts140.sum()
        val nonZero140 = counts140.count { it > 0 }
        val largest140 = counts140.maxOrNull() ?: 0
        val concentration140 = if (total140 > 0) largest140 * 100.0 / total140 else 0.0
        val hhi140 = if (total140 > 0) counts140.sumOf { count ->
            val share = count.toDouble() / total140
            share * share
        } else 0.0
        result.append("Valid observations: %d\n".format(total140))
        result.append("Occupied gap bands: %d of %d\n".format(nonZero140, bands140.size))
        result.append("Largest band share: %.2f%%\n".format(concentration140))
        result.append("Band concentration (HHI, 0–1): %.4f\n".format(hhi140))
        bands140.forEachIndexed { index, band ->
            result.append("%s: %d (%.2f%%)\n".format(band, counts140[index], counts140[index] * 100.0 / total140))
        }
        result.append("Concentration statistics describe the distribution across defined gap bands only; they are not inferential, predictive, or evidence of an astrological effect.\n")
    }

fun appendStep141GapBandEntropy(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 141: Gap Band Entropy Profile ---\n")
        val gaps141 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb) else null
        }
        if (gaps141.isEmpty()) {
            result.append("Gap-band entropy unavailable: no valid observations.\n")
            return
        }
        val bands141 = listOf("0–5", "6–10", "11–15", "16–20", "21+")
        val counts141 = listOf(
            gaps141.count { it in 0..5 },
            gaps141.count { it in 6..10 },
            gaps141.count { it in 11..15 },
            gaps141.count { it in 16..20 },
            gaps141.count { it >= 21 }
        )
        val total141 = counts141.sum()
        val probabilities141 = counts141.filter { it > 0 }.map { it.toDouble() / total141 }
        val entropy141 = probabilities141.sumOf { probability -> -probability * kotlin.math.ln(probability) }
        val maxEntropy141 = kotlin.math.ln(bands141.size.toDouble())
        val normalized141 = if (maxEntropy141 > 0.0) entropy141 / maxEntropy141 else 0.0
        result.append("Valid observations: %d\n".format(total141))
        result.append("Occupied bands: %d of %d\n".format(probabilities141.size, bands141.size))
        result.append("Entropy (natural-log units): %.4f\n".format(entropy141))
        result.append("Normalized entropy (0–1): %.4f\n".format(normalized141))
        bands141.forEachIndexed { index, band ->
            result.append("%s: %d (%.2f%%)\n".format(band, counts141[index], counts141[index] * 100.0 / total141))
        }
        result.append("Entropy summarizes spread across defined gap bands only; it is descriptive and not predictive or evidence of astrological effect.\n")
    }

fun appendStep142GapBandCumulativeProfile(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 142: Gap Band Cumulative Profile ---\n")
        val gaps142 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb) else null
        }
        if (gaps142.isEmpty()) {
            result.append("Cumulative gap profile unavailable: no valid observations.\n")
            return
        }
        val total142 = gaps142.size
        val thresholds142 = listOf(5, 10, 15, 20)
        result.append("Valid observations: %d\n".format(total142))
        thresholds142.forEach { threshold ->
            val count142 = gaps142.count { it <= threshold }
            val pct142 = count142 * 100.0 / total142
            result.append("Gap <= %d: %d (%.2f%%)\n".format(threshold, count142, pct142))
        }
        val above20Count142 = gaps142.count { it > 20 }
        result.append("Gap > 20: %d (%.2f%%)\n".format(above20Count142, above20Count142 * 100.0 / total142))
        result.append("Cumulative proportions summarize observed absolute gaps only; they are descriptive and not predictive or evidence of an astrological effect.\n")
    }

fun appendStep143ExtendedGapThresholdProfile(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 143: Extended Gap Threshold Profile ---\n")
        val gaps143 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb) else null
        }
        if (gaps143.isEmpty()) {
            result.append("Extended threshold profile unavailable: no valid observations.\n")
            return
        }
        val total143 = gaps143.size
        val thresholds143 = listOf(25, 30, 35, 40, 45, 50)
        result.append("Valid observations: %d\n".format(total143))
        thresholds143.forEach { threshold ->
            val count143 = gaps143.count { it <= threshold }
            val pct143 = count143 * 100.0 / total143
            result.append("Gap <= %d: %d (%.2f%%)\n".format(threshold, count143, pct143))
        }
        val above50Count143 = gaps143.count { it > 50 }
        result.append("Gap > 50: %d (%.2f%%)\n".format(above50Count143, above50Count143 * 100.0 / total143))
        result.append("Extended thresholds describe observed absolute gap coverage only; they do not establish prediction, causation, or astrological validity.\n")
    }

fun appendStep144GapIntervalDistribution(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 144: Gap Interval Distribution ---\n")
        val gaps144 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb) else null
        }
        if (gaps144.isEmpty()) {
            result.append("Gap interval distribution unavailable: no valid observations.\n")
            return
        }
        val total144 = gaps144.size
        val intervals144 = listOf(
            Pair("0-10", 0..10),
            Pair("11-20", 11..20),
            Pair("21-30", 21..30),
            Pair("31-40", 31..40),
            Pair("41-50", 41..50),
            Pair("51+", 51..Int.MAX_VALUE)
        )
        result.append("Valid observations: %d\n".format(total144))
        intervals144.forEach { (label, range) ->
            val count144 = gaps144.count { it in range }
            result.append("Gap %s: %d (%.2f%%)\n".format(label, count144, count144 * 100.0 / total144))
        }
        result.append("Interval counts partition observed absolute gaps; they are descriptive and not predictive or evidence of an astrological effect.\n")
    }

fun appendStep145GapIntervalStatistics(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 145: Gap Interval Statistics ---\n")
        val gaps145 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb) else null
        }
        if (gaps145.isEmpty()) {
            result.append("Gap interval statistics unavailable: no valid observations.\n")
            return
        }
        val intervals145 = listOf(
            Pair("0-10", 0..10), Pair("11-20", 11..20), Pair("21-30", 21..30),
            Pair("31-40", 31..40), Pair("41-50", 41..50), Pair("51+", 51..Int.MAX_VALUE)
        )
        result.append("Valid observations: %d\n".format(gaps145.size))
        intervals145.forEach { (label, range) ->
            val values = gaps145.filter { it in range }.sorted()
            if (values.isEmpty()) {
                result.append("Interval %s: no observations\n".format(label))
            } else {
                val mean = values.average()
                val median = if (values.size % 2 == 1) values[values.size / 2].toDouble()
                    else (values[values.size / 2 - 1] + values[values.size / 2]) / 2.0
                result.append("Interval %s: count=%d, mean=%.2f, median=%.2f\n".format(label, values.size, mean, median))
            }
        }
        val sorted145 = gaps145.sorted()
        val overallMean = gaps145.average()
        val overallMedian = if (sorted145.size % 2 == 1) sorted145[sorted145.size / 2].toDouble()
            else (sorted145[sorted145.size / 2 - 1] + sorted145[sorted145.size / 2]) / 2.0
        result.append("Overall mean absolute gap: %.2f\n".format(overallMean))
        result.append("Overall median absolute gap: %.2f\n".format(overallMedian))
        result.append("Interval mean and median summarize observed gaps descriptively; they do not imply prediction, causation, or astrological validity.\n")
    }

fun appendStep146GapIntervalDispersion(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 146: Gap Interval Dispersion ---\n")
        val gaps146 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb) else null
        }
        if (gaps146.isEmpty()) {
            result.append("Gap dispersion unavailable: no valid observations.\n")
            return
        }
        val intervals146 = listOf(
            Pair("0-10", 0..10), Pair("11-20", 11..20), Pair("21-30", 21..30),
            Pair("31-40", 31..40), Pair("41-50", 41..50), Pair("51+", 51..Int.MAX_VALUE)
        )
        result.append("Valid observations: %d\n".format(gaps146.size))
        intervals146.forEach { (label, range) ->
            val values = gaps146.filter { it in range }
            if (values.isEmpty()) {
                result.append("Interval %s: no observations\n".format(label))
            } else {
                val mean146 = values.average()
                val variance146 = values.map { (it - mean146) * (it - mean146) }.average()
                val sd146 = kotlin.math.sqrt(variance146)
                result.append("Interval %s: count=%d, variance=%.2f, standard deviation=%.2f\n".format(label, values.size, variance146, sd146))
            }
        }
        result.append("Within-interval variance and standard deviation describe observed absolute-gap dispersion only; they do not establish prediction, causation, or astrological validity.\n")
    }

fun appendStep147GapIntervalRangeProfile(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 147: Gap Interval Range Profile ---\n")
        val gaps147 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb) else null
        }
        if (gaps147.isEmpty()) {
            result.append("Gap range profile unavailable: no valid observations.\n")
            return
        }
        val intervals147 = listOf(
            Pair("0-10", 0..10), Pair("11-20", 11..20), Pair("21-30", 21..30),
            Pair("31-40", 31..40), Pair("41-50", 41..50), Pair("51+", 51..Int.MAX_VALUE)
        )
        result.append("Valid observations: %d\n".format(gaps147.size))
        intervals147.forEach { (label, range) ->
            val values = gaps147.filter { it in range }
            if (values.isEmpty()) {
                result.append("Interval %s: no observations\n".format(label))
            } else {
                val min147 = values.minOrNull() ?: 0
                val max147 = values.maxOrNull() ?: 0
                result.append("Interval %s: count=%d, min=%d, max=%d, range=%d\n".format(label, values.size, min147, max147, max147 - min147))
            }
        }
        result.append("Interval ranges summarize observed values within each band only; they do not establish prediction, causation, or astrological validity.\n")
    }

fun appendStep148GapIntervalCoverage(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 148: Gap Interval Coverage ---\n")
        val gaps148 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb) else null
        }
        if (gaps148.isEmpty()) {
            result.append("Gap interval coverage unavailable: no valid observations.\n")
            return
        }
        val intervals148 = listOf(
            Pair("0-10", 0..10), Pair("11-20", 11..20), Pair("21-30", 21..30),
            Pair("31-40", 31..40), Pair("41-50", 41..50), Pair("51+", 51..Int.MAX_VALUE)
        )
        val occupied148 = intervals148.count { (_, range) -> gaps148.any { it in range } }
        val empty148 = intervals148.size - occupied148
        val coverage148 = occupied148.toDouble() / intervals148.size * 100.0
        result.append("Valid observations: %d\n".format(gaps148.size))
        result.append("Intervals defined: %d\n".format(intervals148.size))
        result.append("Occupied intervals: %d\n".format(occupied148))
        result.append("Empty intervals: %d\n".format(empty148))
        result.append("Interval coverage: %.1f%%\n".format(coverage148))
        intervals148.forEach { (label, range) ->
            val count = gaps148.count { it in range }
            val pct = count.toDouble() / gaps148.size * 100.0
            result.append("Interval %s: count=%d, share=%.1f%%, %s\n".format(label, count, pct, if (count > 0) "occupied" else "empty"))
        }
        result.append("Coverage reflects observed occupancy of the defined absolute-gap intervals only; it is descriptive and does not establish prediction, causation, or astrological validity.\n")
    }

fun appendStep149GapIntervalCoverageDetail(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 149: Gap Interval Coverage Detail ---\n")
        val gaps149 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb) else null
        }
        if (gaps149.isEmpty()) {
            result.append("Coverage detail unavailable: no valid observations.\n")
            return
        }
        val intervals149 = listOf(
            Pair("0-10", 0..10), Pair("11-20", 11..20), Pair("21-30", 21..30),
            Pair("31-40", 31..40), Pair("41-50", 41..50), Pair("51+", 51..Int.MAX_VALUE)
        )
        result.append("Interval coverage detail (occupied/empty):\n")
        intervals149.forEach { (label, range) ->
            val count = gaps149.count { it in range }
            val status = if (count > 0) "OCCUPIED" else "EMPTY"
            val share = count.toDouble() / gaps149.size * 100.0
            result.append("$label | $status | count=$count | share=%.2f%%\n".format(share))
        }
        result.append("Total valid gap observations: ${gaps149.size}\n")
        result.append("This is a descriptive interval audit, not predictive or causal evidence.\n")
    }

fun appendStep150GapIntervalBalance(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 150: Gap Interval Balance Summary ---\n")
        val gaps150 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb) else null
        }
        if (gaps150.isEmpty()) {
            result.append("Balance summary unavailable: no valid observations.\n")
            return
        }
        val intervals150 = listOf(
            Pair("0-10", 0..10), Pair("11-20", 11..20), Pair("21-30", 21..30),
            Pair("31-40", 31..40), Pair("41-50", 41..50), Pair("51+", 51..Int.MAX_VALUE)
        )
        val counts150 = intervals150.map { (_, range) -> gaps150.count { it in range } }
        val maxCount150 = counts150.maxOrNull() ?: 0
        val minCount150 = counts150.minOrNull() ?: 0
        val meanCount150 = counts150.average()
        result.append("Total observations: %d\n".format(gaps150.size))
        result.append("Interval count mean: %.2f\n".format(meanCount150))
        result.append("Highest interval count: %d\n".format(maxCount150))
        result.append("Lowest interval count: %d\n".format(minCount150))
        result.append("Count range across intervals: %d\n".format(maxCount150 - minCount150))
        intervals150.forEachIndexed { index, (label, _) ->
            val count = counts150[index]
            val delta = count - meanCount150
            result.append("%s | count=%d | deviation-from-mean=%.2f\n".format(label, count, delta))
        }
        result.append("This interval balance summary is descriptive only and does not imply prediction or causal/astrological validity.\n")
    }

fun appendStep151GapIntervalDistributionConcentration(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 151: Gap Interval Distribution Concentration ---\n")
        val gaps151 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb) else null
        }
        if (gaps151.isEmpty()) {
            result.append("Concentration analysis unavailable: no valid observations.\n")
            return
        }
        val ranges151 = listOf(
            Pair("0-10", 0..10), Pair("11-20", 11..20), Pair("21-30", 21..30),
            Pair("31-40", 31..40), Pair("41-50", 41..50), Pair("51+", 51..Int.MAX_VALUE)
        )
        val counts151 = ranges151.map { (_, range) -> gaps151.count { it in range } }
        val total151 = counts151.sum().toDouble()
        val shares151 = counts151.map { it / total151 }
        val hhi151 = shares151.sumOf { it * it }
        val nonZero151 = shares151.count { it > 0.0 }
        val normalized151 = if (nonZero151 > 1) {
            val entropy151 = -shares151.filter { it > 0.0 }.sumOf { it * kotlin.math.ln(it) }
            entropy151 / kotlin.math.ln(nonZero151.toDouble())
        } else 0.0
        result.append("Total observations: %d\n".format(gaps151.size))
        result.append("Largest interval share: %.2f%%\n".format((shares151.maxOrNull() ?: 0.0) * 100.0))
        result.append("Concentration index (sum of squared shares): %.4f\n".format(hhi151))
        result.append("Normalized interval entropy: %.4f\n".format(normalized151))
        ranges151.forEachIndexed { index, (label, _) ->
            result.append("%s | count=%d | share=%.2f%%\n".format(label, counts151[index], shares151[index] * 100.0))
        }
        result.append("Distribution concentration metrics are descriptive only and do not imply prediction or causal/astrological validity.\n")
    }

fun appendStep152GapIntervalDispersionProfile(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 152: Gap Interval Dispersion Profile ---\n")
        val gaps152 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb) else null
        }
        if (gaps152.isEmpty()) {
            result.append("Dispersion profile unavailable: no valid observations.\n")
            return
        }
        val ranges152 = listOf(
            Pair("0-10", 0..10), Pair("11-20", 11..20), Pair("21-30", 21..30),
            Pair("31-40", 31..40), Pair("41-50", 41..50), Pair("51+", 51..Int.MAX_VALUE)
        )
        val counts152 = ranges152.map { (_, range) -> gaps152.count { it in range } }
        val mean152 = counts152.average()
        val variance152 = counts152.map { (it - mean152) * (it - mean152) }.average()
        val sd152 = kotlin.math.sqrt(variance152)
        val cv152 = if (mean152 != 0.0) sd152 / mean152 else 0.0
        result.append("Valid gap observations: %d\n".format(gaps152.size))
        result.append("Interval-bin count mean: %.2f\n".format(mean152))
        result.append("Interval-bin count variance: %.2f\n".format(variance152))
        result.append("Interval-bin count standard deviation: %.2f\n".format(sd152))
        result.append("Interval-bin count coefficient of variation: %.4f\n".format(cv152))
        ranges152.forEachIndexed { index, (label, _) ->
            result.append("%s | count=%d | deviation-from-mean=%.2f\n".format(label, counts152[index], counts152[index] - mean152))
        }
        result.append("Bin-count dispersion is a descriptive summary and does not establish predictive or causal validity.\n")
    }

fun appendStep153GapIntervalRelativeRepresentation(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 153: Gap Interval Relative Representation ---\n")
        val gaps153 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb) else null
        }
        if (gaps153.isEmpty()) {
            result.append("Relative representation unavailable: no valid observations.\n")
            return
        }
        val ranges153 = listOf(
            Pair("0-10", 0..10), Pair("11-20", 11..20), Pair("21-30", 21..30),
            Pair("31-40", 31..40), Pair("41-50", 41..50), Pair("51+", 51..Int.MAX_VALUE)
        )
        val counts153 = ranges153.map { (_, range) -> gaps153.count { it in range } }
        val mean153 = counts153.average()
        val variance153 = counts153.map { (it - mean153) * (it - mean153) }.average()
        val sd153 = kotlin.math.sqrt(variance153)
        result.append("Valid observations: %d\n".format(gaps153.size))
        result.append("Expected equal-bin count (descriptive baseline): %.2f\n".format(mean153))
        ranges153.forEachIndexed { index, (label, _) ->
            val z153 = if (sd153 > 0.0) (counts153[index] - mean153) / sd153 else 0.0
            val status153 = when {
                counts153[index] > mean153 -> "Above bin-count mean"
                counts153[index] < mean153 -> "Below bin-count mean"
                else -> "At bin-count mean"
            }
            result.append("%s | count=%d | relative-z=%.3f | %s\n".format(label, counts153[index], z153, status153))
        }
        val min153 = counts153.minOrNull() ?: 0
        val max153 = counts153.maxOrNull() ?: 0
        result.append("Max/min bin-count ratio: %s\n".format(if (min153 > 0) "%.3f".format(max153.toDouble() / min153) else "undefined (minimum bin count is zero)"))
        result.append("Relative representation is descriptive and is not a test of statistical significance or predictive validity.\n")
    }

fun appendStep154GapIntervalRankAndDominance(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 154: Gap Interval Rank and Dominance ---\n")
        val gaps154 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb) else null
        }
        if (gaps154.isEmpty()) {
            result.append("Rank/dominance summary unavailable: no valid observations.\n")
            return
        }
        val ranges154 = listOf(
            Pair("0-10", 0..10), Pair("11-20", 11..20), Pair("21-30", 21..30),
            Pair("31-40", 31..40), Pair("41-50", 41..50), Pair("51+", 51..Int.MAX_VALUE)
        )
        val counts154 = ranges154.map { (_, range) -> gaps154.count { it in range } }
        val total154 = counts154.sum()
        val max154 = counts154.maxOrNull() ?: 0
        val topIndices154 = counts154.indices.filter { counts154[it] == max154 }
        result.append("Total valid observations: %d\n".format(total154))
        result.append("Highest-count interval(s): %s\n".format(topIndices154.joinToString(", ") { ranges154[it].first }))
        result.append("Dominant interval share: %.2f%%\n".format(if (total154 > 0) max154 * 100.0 / total154 else 0.0))
        val sorted154 = counts154.indices.sortedWith(compareByDescending<Int> { counts154[it] }.thenBy { it })
        result.append("Ranked intervals (ties share rank):\n")
        var previousCount154: Int? = null
        var rank154 = 0
        sorted154.forEachIndexed { order, index ->
            if (previousCount154 != counts154[index]) rank154 = order + 1
            val share154 = if (total154 > 0) counts154[index] * 100.0 / total154 else 0.0
            result.append("Rank %d | %s | count=%d | share=%.2f%%\n".format(rank154, ranges154[index].first, counts154[index], share154))
            previousCount154 = counts154[index]
        }
        result.append("Ranking and dominance are descriptive summaries only; they do not establish statistical significance or predictive validity.\n")
    }

fun appendStep155AdjacentIntervalContrast(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 155: Adjacent Gap Interval Contrast ---\n")
        val gaps155 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb) else null
        }
        if (gaps155.isEmpty()) {
            result.append("Adjacent-interval contrast unavailable: no valid observations.\n")
            return
        }
        val ranges155 = listOf(
            Pair("0-10", 0..10), Pair("11-20", 11..20), Pair("21-30", 21..30),
            Pair("31-40", 31..40), Pair("41-50", 41..50), Pair("51+", 51..Int.MAX_VALUE)
        )
        val counts155 = ranges155.map { (_, range) -> gaps155.count { it in range } }
        val total155 = counts155.sum()
        val shares155 = counts155.map { if (total155 > 0) it * 100.0 / total155 else 0.0 }
        result.append("Valid observations: %d\n".format(total155))
        for (i in 0 until ranges155.size - 1) {
            val difference155 = counts155[i + 1] - counts155[i]
            val shareDiff155 = shares155[i + 1] - shares155[i]
            val direction155 = when { difference155 > 0 -> "next interval higher"; difference155 < 0 -> "next interval lower"; else -> "equal counts" }
            result.append("%s vs %s | counts=%d/%d | count-difference=%d | share-difference=%.2f pp | %s\n".format(
                ranges155[i].first, ranges155[i + 1].first, counts155[i], counts155[i + 1], difference155, shareDiff155, direction155
            ))
        }
        result.append("Adjacent contrasts are descriptive comparisons only; they do not establish significance or predictive validity.\n")
    }

fun appendStep156GapIntervalCumulativeShares(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 156: Gap Interval Cumulative Shares ---\n")
        val gaps156 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb) else null
        }
        if (gaps156.isEmpty()) {
            result.append("Cumulative-share profile unavailable: no valid observations.\n")
            return
        }
        val ranges156 = listOf(
            Pair("0-10", 0..10), Pair("11-20", 11..20), Pair("21-30", 21..30),
            Pair("31-40", 31..40), Pair("41-50", 41..50), Pair("51+", 51..Int.MAX_VALUE)
        )
        val counts156 = ranges156.map { (_, range) -> gaps156.count { it in range } }
        val total156 = counts156.sum()
        var cumulative156 = 0
        result.append("Valid observations: %d\n".format(total156))
        ranges156.forEachIndexed { index, interval ->
            cumulative156 += counts156[index]
            val binShare156 = if (total156 > 0) counts156[index] * 100.0 / total156 else 0.0
            val cumulativeShare156 = if (total156 > 0) cumulative156 * 100.0 / total156 else 0.0
            result.append("%s | count=%d | bin-share=%.2f%% | cumulative-count=%d | cumulative-share=%.2f%%\n".format(
                interval.first, counts156[index], binShare156, cumulative156, cumulativeShare156
            ))
        }
        result.append("Cumulative shares summarize the distribution descriptively and do not imply prediction or statistical significance.\n")
    }

fun appendStep157GapIntervalThresholdMilestones(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 157: Gap Interval Cumulative Threshold Milestones ---\n")
        val gaps157 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb) else null
        }
        if (gaps157.isEmpty()) {
            result.append("Threshold milestones unavailable: no valid observations.\n")
            return
        }
        val ranges157 = listOf(
            Pair("0-10", 0..10), Pair("11-20", 11..20), Pair("21-30", 21..30),
            Pair("31-40", 31..40), Pair("41-50", 41..50), Pair("51+", 51..Int.MAX_VALUE)
        )
        val counts157 = ranges157.map { (_, range) -> gaps157.count { it in range } }
        val total157 = counts157.sum()
        val milestones157 = listOf(25.0, 50.0, 75.0, 90.0)
        result.append("Valid observations: %d\n".format(total157))
        milestones157.forEach { target157 ->
            var cumulative157 = 0
            var reached157: String? = null
            ranges157.forEachIndexed { index, interval ->
                cumulative157 += counts157[index]
                val share157 = cumulative157 * 100.0 / total157
                if (reached157 == null && share157 >= target157) reached157 = interval.first
            }
            result.append("Cumulative %.0f%% milestone reached at interval: %s\n".format(target157, reached157 ?: "not reached"))
        }
        result.append("Milestones identify cumulative distribution thresholds across ordered gap bins; they are descriptive only.\n")
    }

fun appendStep158GapIntervalPercentileAnchors(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 158: Gap Interval Percentile Anchors ---\n")
        val gaps158 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb) else null
        }.sorted()
        if (gaps158.isEmpty()) {
            result.append("Percentile anchors unavailable: no valid observations.\n")
            return
        }
        val percentiles158 = listOf(10, 25, 50, 75, 90, 95)
        result.append("Valid observations: %d\n".format(gaps158.size))
        percentiles158.forEach { p158 ->
            val index158 = (((p158 / 100.0) * gaps158.size).toInt() - 1).coerceIn(0, gaps158.lastIndex)
            result.append("P%d gap value: %d\n".format(p158, gaps158[index158]))
        }
        result.append("Percentile anchors summarize the sorted observed gap values; descriptive only.\n")
    }

fun appendStep159GapIntervalPercentileSpread(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 159: Gap Interval Percentile Spread ---\n")
        val gaps159 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb) else null
        }.sorted()
        if (gaps159.isEmpty()) {
            result.append("Percentile spread unavailable: no valid observations.\n")
            return
        }
        fun percentile159(p: Int): Int {
            val index = (((p / 100.0) * gaps159.size).toInt() - 1).coerceIn(0, gaps159.lastIndex)
            return gaps159[index]
        }
        val p10_159 = percentile159(10)
        val p25_159 = percentile159(25)
        val p50_159 = percentile159(50)
        val p75_159 = percentile159(75)
        val p90_159 = percentile159(90)
        val p95_159 = percentile159(95)
        result.append("Valid observations: %d\n".format(gaps159.size))
        result.append("P90-P10 spread: %d\n".format(p90_159 - p10_159))
        result.append("P75-P25 interquartile spread: %d\n".format(p75_159 - p25_159))
        result.append("P95-P50 upper spread: %d\n".format(p95_159 - p50_159))
        result.append("P50-P10 lower spread: %d\n".format(p50_159 - p10_159))
        result.append("Percentile spread indicators describe dispersion in observed gap values; descriptive only.\n")
    }

fun appendStep160GapIntervalPercentileAsymmetry(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 160: Gap Interval Percentile Asymmetry ---\n")
        val gaps160 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb) else null
        }.sorted()
        if (gaps160.isEmpty()) {
            result.append("Percentile asymmetry unavailable: no valid observations.\n")
            return
        }
        fun percentile160(p: Int): Int {
            val index = (((p / 100.0) * gaps160.size).toInt() - 1).coerceIn(0, gaps160.lastIndex)
            return gaps160[index]
        }
        val p10 = percentile160(10)
        val p25 = percentile160(25)
        val p50 = percentile160(50)
        val p75 = percentile160(75)
        val p90 = percentile160(90)
        val lower = (p50 - p10).toDouble()
        val upper = (p90 - p50).toDouble()
        val interquartileLower = (p50 - p25).toDouble()
        val interquartileUpper = (p75 - p50).toDouble()
        val totalSpread = lower + upper
        val asymmetry = if (totalSpread == 0.0) 0.0 else (upper - lower) / totalSpread
        val iqrTotal = interquartileLower + interquartileUpper
        val iqrAsymmetry = if (iqrTotal == 0.0) 0.0 else (interquartileUpper - interquartileLower) / iqrTotal
        result.append("Valid observations: %d\n".format(gaps160.size))
        result.append("P50-P10 lower spread: %.2f\n".format(lower))
        result.append("P90-P50 upper spread: %.2f\n".format(upper))
        result.append("Normalized P10-P50-P90 asymmetry: %.3f\n".format(asymmetry))
        result.append("Normalized interquartile asymmetry: %.3f\n".format(iqrAsymmetry))
        result.append("Positive values indicate relatively wider upper spreads; negative values indicate relatively wider lower spreads. Descriptive only.\n")
    }

fun appendStep161GapIntervalShapeClassification(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 161: Gap Interval Shape Classification ---\n")
        val gaps161 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb) else null
        }.sorted()
        if (gaps161.isEmpty()) {
            result.append("Shape classification unavailable: no valid observations.\n")
            return
        }
        fun percentile161(p: Int): Int {
            val index = (((p / 100.0) * gaps161.size).toInt() - 1).coerceIn(0, gaps161.lastIndex)
            return gaps161[index]
        }
        val p10 = percentile161(10)
        val p25 = percentile161(25)
        val p50 = percentile161(50)
        val p75 = percentile161(75)
        val p90 = percentile161(90)
        val lower = (p50 - p10).toDouble()
        val upper = (p90 - p50).toDouble()
        val lowerIqr = (p50 - p25).toDouble()
        val upperIqr = (p75 - p50).toDouble()
        val spread = lower + upper
        val iqrSpread = lowerIqr + upperIqr
        val asymmetry = if (spread == 0.0) 0.0 else (upper - lower) / spread
        val iqrAsymmetry = if (iqrSpread == 0.0) 0.0 else (upperIqr - lowerIqr) / iqrSpread
        val classification = when {
            spread == 0.0 -> "Equal / zero percentile spread"
            asymmetry > 0.15 -> "Upper-side wider (positive asymmetry)"
            asymmetry < -0.15 -> "Lower-side wider (negative asymmetry)"
            else -> "Approximately symmetric percentile spread"
        }
        val iqrClassification = when {
            iqrSpread == 0.0 -> "Equal / zero interquartile spread"
            iqrAsymmetry > 0.15 -> "Upper interquartile side wider"
            iqrAsymmetry < -0.15 -> "Lower interquartile side wider"
            else -> "Approximately balanced interquartile spread"
        }
        result.append("Valid observations: %d\n".format(gaps161.size))
        result.append("P10: %d | P25: %d | P50: %d | P75: %d | P90: %d\n".format(p10, p25, p50, p75, p90))
        result.append("Percentile shape: %s\n".format(classification))
        result.append("Normalized asymmetry: %.3f\n".format(asymmetry))
        result.append("Interquartile shape: %s\n".format(iqrClassification))
        result.append("Normalized interquartile asymmetry: %.3f\n".format(iqrAsymmetry))
        result.append("Shape labels are descriptive summaries of observed values, not inferential or predictive results.\n")
    }

fun appendStep162GapIntervalTailBalance(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 162: Gap Interval Tail Balance ---\n")
        val values = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb) else null
        }.sorted()
        if (values.isEmpty()) {
            result.append("Tail balance unavailable: no valid observations.\n")
            return
        }
        fun q162(p: Double): Int {
            val idx = ((p * values.size).toInt() - 1).coerceIn(0, values.lastIndex)
            return values[idx]
        }
        val p10 = q162(0.10)
        val p25 = q162(0.25)
        val p50 = q162(0.50)
        val p75 = q162(0.75)
        val p90 = q162(0.90)
        val lowerTail = (p50 - p10).toDouble()
        val upperTail = (p90 - p50).toDouble()
        val totalTail = lowerTail + upperTail
        val balance = if (totalTail == 0.0) 0.0 else (upperTail - lowerTail) / totalTail
        val lowerIqrHalf = (p50 - p25).toDouble()
        val upperIqrHalf = (p75 - p50).toDouble()
        val iqrTotal = lowerIqrHalf + upperIqrHalf
        val iqrBalance = if (iqrTotal == 0.0) 0.0 else (upperIqrHalf - lowerIqrHalf) / iqrTotal
        val label = when {
            totalTail == 0.0 -> "Equal / zero tail spread"
            balance > 0.15 -> "Upper tail wider"
            balance < -0.15 -> "Lower tail wider"
            else -> "Tail spreads approximately balanced"
        }
        result.append("Valid observations: %d\n".format(values.size))
        result.append("P10/P25/P50/P75/P90: %d / %d / %d / %d / %d\n".format(p10, p25, p50, p75, p90))
        result.append("Lower tail spread (P50-P10): %.2f\n".format(lowerTail))
        result.append("Upper tail spread (P90-P50): %.2f\n".format(upperTail))
        result.append("Normalized tail balance: %.3f\n".format(balance))
        result.append("Tail balance profile: %s\n".format(label))
        result.append("Normalized IQR-half balance: %.3f\n".format(iqrBalance))
        result.append("This is a descriptive tail-balance summary of observed gaps.\n")
    }

fun appendStep163GapIntervalTailExtension(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 163: Gap Interval Tail Extension ---\n")
        val values = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb) else null
        }.sorted()
        if (values.isEmpty()) {
            result.append("Tail-extension profile unavailable: no valid observations.\n")
            return
        }
        fun q163(p: Double): Int {
            val idx = ((p * values.size).toInt() - 1).coerceIn(0, values.lastIndex)
            return values[idx]
        }
        val p10 = q163(0.10)
        val p25 = q163(0.25)
        val p50 = q163(0.50)
        val p75 = q163(0.75)
        val p90 = q163(0.90)
        val lowerOuter = (p25 - p10).toDouble()
        val upperOuter = (p90 - p75).toDouble()
        val central = (p75 - p25).toDouble()
        val outerTotal = lowerOuter + upperOuter
        val outerBalance = if (outerTotal == 0.0) 0.0 else (upperOuter - lowerOuter) / outerTotal
        val tailCentralRatio = if (central == 0.0) 0.0 else outerTotal / central
        val profile = when {
            outerTotal == 0.0 -> "Outer percentile bands have zero spread"
            outerBalance > 0.15 -> "Upper outer band wider"
            outerBalance < -0.15 -> "Lower outer band wider"
            else -> "Outer bands approximately balanced"
        }
        result.append("Valid observations: %d\n".format(values.size))
        result.append("P10/P25/P50/P75/P90: %d / %d / %d / %d / %d\n".format(p10, p25, p50, p75, p90))
        result.append("Lower outer band (P25-P10): %.2f\n".format(lowerOuter))
        result.append("Upper outer band (P90-P75): %.2f\n".format(upperOuter))
        result.append("Outer-band balance index: %.3f\n".format(outerBalance))
        result.append("Outer-band profile: %s\n".format(profile))
        result.append("Central percentile span (P75-P25): %.2f\n".format(central))
        result.append("Outer-band to central-span ratio: %.3f\n".format(tailCentralRatio))
        result.append("Descriptive comparison of outer percentile bands; not a predictive or causal measure.\n")
    }

fun appendStep164GapIntervalInnerOuterSpread(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 164: Gap Interval Inner vs Outer Spread ---\n")
        val values = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb) else null
        }.sorted()
        if (values.isEmpty()) {
            result.append("Inner/outer spread profile unavailable: no valid observations.\n")
            return
        }
        fun q164(p: Double): Int {
            val idx = ((p * values.size).toInt() - 1).coerceIn(0, values.lastIndex)
            return values[idx]
        }
        val p10 = q164(0.10)
        val p25 = q164(0.25)
        val p50 = q164(0.50)
        val p75 = q164(0.75)
        val p90 = q164(0.90)
        val innerLower = (p50 - p25).toDouble()
        val innerUpper = (p75 - p50).toDouble()
        val innerTotal = innerLower + innerUpper
        val outerLower = (p25 - p10).toDouble()
        val outerUpper = (p90 - p75).toDouble()
        val outerTotal = outerLower + outerUpper
        val innerOuterRatio = if (outerTotal == 0.0) 0.0 else innerTotal / outerTotal
        val expansion = if (innerTotal == 0.0) 0.0 else outerTotal / innerTotal
        val comparison = when {
            innerTotal == 0.0 && outerTotal == 0.0 -> "Both inner and outer bands have zero spread"
            innerTotal == 0.0 -> "Inner spread is zero; ratio not informative"
            outerTotal == 0.0 -> "Outer spread is zero"
            outerTotal > innerTotal -> "Outer spread exceeds inner spread"
            outerTotal < innerTotal -> "Inner spread exceeds outer spread"
            else -> "Inner and outer spreads are equal"
        }
        result.append("Valid observations: %d\n".format(values.size))
        result.append("P10/P25/P50/P75/P90: %d / %d / %d / %d / %d\n".format(p10, p25, p50, p75, p90))
        result.append("Inner lower half-span (P50-P25): %.2f\n".format(innerLower))
        result.append("Inner upper half-span (P75-P50): %.2f\n".format(innerUpper))
        result.append("Inner total span (P75-P25): %.2f\n".format(innerTotal))
        result.append("Outer lower span (P25-P10): %.2f\n".format(outerLower))
        result.append("Outer upper span (P90-P75): %.2f\n".format(outerUpper))
        result.append("Outer total span: %.2f\n".format(outerTotal))
        result.append("Inner-to-outer spread ratio: %.3f\n".format(innerOuterRatio))
        result.append("Outer-to-inner expansion ratio: %.3f\n".format(expansion))
        result.append("Spread comparison: %s\n".format(comparison))
        result.append("Descriptive percentile-band comparison; not a predictive or causal measure.\n")
    }

fun appendStep165PercentileBandRelativeBalance(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 165: Percentile Band Relative Balance ---\n")
        val values = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb) else null
        }.sorted()
        if (values.isEmpty()) {
            result.append("Relative percentile-band balance unavailable: no valid observations.\n")
            return
        }
        fun q165(p: Double): Int {
            val idx = ((p * values.size).toInt() - 1).coerceIn(0, values.lastIndex)
            return values[idx]
        }
        val p10 = q165(0.10); val p25 = q165(0.25); val p50 = q165(0.50)
        val p75 = q165(0.75); val p90 = q165(0.90)
        val lowerOuter = (p25 - p10).toDouble()
        val upperOuter = (p90 - p75).toDouble()
        val outerTotal = lowerOuter + upperOuter
        val lowerShare = if (outerTotal == 0.0) 0.0 else lowerOuter / outerTotal * 100.0
        val upperShare = if (outerTotal == 0.0) 0.0 else upperOuter / outerTotal * 100.0
        val balance = if (outerTotal == 0.0) 0.0 else (upperOuter - lowerOuter) / outerTotal
        val label = when {
            outerTotal == 0.0 -> "Outer percentile spans are both zero"
            kotlin.math.abs(balance) < 0.10 -> "Outer bands are relatively balanced"
            balance > 0.0 -> "Upper outer band is wider"
            else -> "Lower outer band is wider"
        }
        result.append("Valid observations: %d\n".format(values.size))
        result.append("P10/P25/P50/P75/P90: %d / %d / %d / %d / %d\n".format(p10,p25,p50,p75,p90))
        result.append("Lower outer span (P25-P10): %.2f (%.1f%%)\n".format(lowerOuter,lowerShare))
        result.append("Upper outer span (P90-P75): %.2f (%.1f%%)\n".format(upperOuter,upperShare))
        result.append("Normalized outer-band balance (-1 to +1): %.3f\n".format(balance))
        result.append("Relative balance: %s\n".format(label))
        result.append("Descriptive percentile-band balance only; not predictive or causal.\n")
    }

fun appendStep166PercentileBandSymmetryScore(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 166: Percentile Band Symmetry Score ---\n")
        val values = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb) else null
        }.sorted()
        if (values.isEmpty()) {
            result.append("Percentile-band symmetry unavailable: no valid observations.\n")
            return
        }
        fun q166(p: Double): Int {
            val idx = ((p * values.size).toInt() - 1).coerceIn(0, values.lastIndex)
            return values[idx]
        }
        val p10 = q166(0.10); val p25 = q166(0.25); val p50 = q166(0.50)
        val p75 = q166(0.75); val p90 = q166(0.90)
        val lowerHalf = (p50 - p25).toDouble()
        val upperHalf = (p75 - p50).toDouble()
        val total = lowerHalf + upperHalf
        val symmetry = if (total == 0.0) 0.0 else (upperHalf - lowerHalf) / total
        val deviation = kotlin.math.abs(symmetry)
        val ratio = if (lowerHalf == 0.0) {
            if (upperHalf == 0.0) 1.0 else Double.POSITIVE_INFINITY
        } else upperHalf / lowerHalf
        val label = when {
            total == 0.0 -> "Both inner half-spans are zero"
            deviation < 0.10 -> "Approximately symmetric inner bands"
            symmetry > 0.0 -> "Upper inner half-span is wider"
            else -> "Lower inner half-span is wider"
        }
        result.append("Valid observations: %d\n".format(values.size))
        result.append("P10/P25/P50/P75/P90: %d / %d / %d / %d / %d\n".format(p10,p25,p50,p75,p90))
        result.append("Lower inner half-span (P50-P25): %.2f\n".format(lowerHalf))
        result.append("Upper inner half-span (P75-P50): %.2f\n".format(upperHalf))
        result.append("Upper-to-lower half-span ratio: %s\n".format(if (ratio.isInfinite()) "infinite (lower span zero)" else "%.3f".format(ratio)))
        result.append("Normalized symmetry score (-1 to +1): %.3f\n".format(symmetry))
        result.append("Deviation from ideal symmetry (0 to 1): %.3f\n".format(deviation))
        result.append("Symmetry profile: %s\n".format(label))
        result.append("Descriptive percentile symmetry only; not predictive or causal.\n")
    }

fun appendStep167PercentileBandSymmetryStability(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 167: Percentile Band Symmetry Stability ---\n")
        val values = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb) else null
        }.sorted()
        if (values.isEmpty()) {
            result.append("Symmetry stability unavailable: no valid observations.\n")
            return
        }
        fun q167(p: Double): Int {
            val idx = ((p * values.size).toInt() - 1).coerceIn(0, values.lastIndex)
            return values[idx]
        }
        val p10 = q167(0.10); val p25 = q167(0.25); val p50 = q167(0.50)
        val p75 = q167(0.75); val p90 = q167(0.90)
        val innerLower = (p50 - p25).toDouble()
        val innerUpper = (p75 - p50).toDouble()
        val outerLower = (p25 - p10).toDouble()
        val outerUpper = (p90 - p75).toDouble()
        fun normBalance(lower: Double, upper: Double): Double {
            val total = lower + upper
            return if (total == 0.0) 0.0 else (upper - lower) / total
        }
        val innerBalance = normBalance(innerLower, innerUpper)
        val outerBalance = normBalance(outerLower, outerUpper)
        val difference = kotlin.math.abs(innerBalance - outerBalance)
        val stability = (1.0 - difference / 2.0).coerceIn(0.0, 1.0)
        val label = when {
            innerLower + innerUpper + outerLower + outerUpper == 0.0 -> "All compared percentile spans are zero"
            difference < 0.10 -> "Inner and outer symmetry profiles are closely aligned"
            difference < 0.30 -> "Moderate inner-to-outer symmetry variation"
            else -> "Marked inner-to-outer symmetry variation"
        }
        result.append("Valid observations: %d\n".format(values.size))
        result.append("P10/P25/P50/P75/P90: %d / %d / %d / %d / %d\n".format(p10,p25,p50,p75,p90))
        result.append("Inner lower/upper spans: %.2f / %.2f\n".format(innerLower,innerUpper))
        result.append("Outer lower/upper spans: %.2f / %.2f\n".format(outerLower,outerUpper))
        result.append("Inner symmetry balance: %.3f\n".format(innerBalance))
        result.append("Outer symmetry balance: %.3f\n".format(outerBalance))
        result.append("Absolute balance difference: %.3f\n".format(difference))
        result.append("Symmetry stability index (0 to 1): %.3f\n".format(stability))
        result.append("Stability profile: %s\n".format(label))
        result.append("Descriptive comparison only; not predictive or causal.\n")
    }

fun appendStep168SymmetryStabilityTrendProfile(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 168: Symmetry Stability Trend Profile ---\n")
        val values = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb) else null
        }.sorted()
        if (values.isEmpty()) {
            result.append("Trend profile unavailable: no valid observations.\n")
            return
        }
        fun q168(p: Double): Int {
            val idx = ((p * values.size).toInt() - 1).coerceIn(0, values.lastIndex)
            return values[idx]
        }
        val p10 = q168(0.10); val p25 = q168(0.25); val p50 = q168(0.50)
        val p75 = q168(0.75); val p90 = q168(0.90)
        val innerLower = (p50 - p25).toDouble()
        val innerUpper = (p75 - p50).toDouble()
        val outerLower = (p25 - p10).toDouble()
        val outerUpper = (p90 - p75).toDouble()
        val innerTotal = innerLower + innerUpper
        val outerTotal = outerLower + outerUpper
        val innerBalance = if (innerTotal == 0.0) 0.0 else (innerUpper - innerLower) / innerTotal
        val outerBalance = if (outerTotal == 0.0) 0.0 else (outerUpper - outerLower) / outerTotal
        val shift = outerBalance - innerBalance
        val magnitude = kotlin.math.abs(shift)
        val direction = when {
            magnitude < 0.10 -> "No pronounced inner-to-outer balance shift"
            shift > 0.0 -> "Balance shifts toward relatively wider upper outer span"
            else -> "Balance shifts toward relatively wider lower outer span"
        }
        val profile = when {
            magnitude < 0.10 -> "Low shift magnitude"
            magnitude < 0.30 -> "Moderate shift magnitude"
            else -> "High shift magnitude"
        }
        result.append("Valid observations: %d\n".format(values.size))
        result.append("Percentile anchors P10/P25/P50/P75/P90: %d / %d / %d / %d / %d\n".format(p10,p25,p50,p75,p90))
        result.append("Inner balance: %.3f\n".format(innerBalance))
        result.append("Outer balance: %.3f\n".format(outerBalance))
        result.append("Outer-minus-inner balance shift: %.3f\n".format(shift))
        result.append("Shift magnitude: %.3f\n".format(magnitude))
        result.append("Shift direction: %s\n".format(direction))
        result.append("Shift profile: %s\n".format(profile))
        result.append("Snapshot comparison only; it does not represent a temporal trend or prediction.\n")
    }

fun appendStep169SymmetryShiftMagnitudeBands(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 169: Symmetry Shift Magnitude Bands ---\n")
        val values = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb) else null
        }.sorted()
        if (values.isEmpty()) {
            result.append("Magnitude bands unavailable: no valid observations.\n")
            return
        }
        fun q169(p: Double): Int {
            val idx = ((p * values.size).toInt() - 1).coerceIn(0, values.lastIndex)
            return values[idx]
        }
        val p10 = q169(0.10)
        val p25 = q169(0.25)
        val p50 = q169(0.50)
        val p75 = q169(0.75)
        val p90 = q169(0.90)
        val p95 = q169(0.95)
        val mean = values.average()
        val nearZero = values.count { it == 0 }
        val nearZeroShare = nearZero.toDouble() / values.size
        val magnitudeBand = if (p90 <= 1) {
            "Near-zero dominant (P90 <= 1)"
        } else if (p90 <= 3) {
            "Small-to-moderate upper magnitude (P90 <= 3)"
        } else if (p90 <= 6) {
            "Moderate upper magnitude (P90 <= 6)"
        } else {
            "Higher upper magnitude (P90 > 6)"
        }
        result.append("Valid observations: %d\n".format(values.size))
        result.append("Zero-shift observations: %d (%.1f%%)\n".format(nearZero, nearZeroShare * 100.0))
        result.append("Mean absolute shift: %.3f\n".format(mean))
        result.append("Percentile anchors P10/P25/P50/P75/P90/P95: %d / %d / %d / %d / %d / %d\n".format(p10,p25,p50,p75,p90,p95))
        result.append("P90-P10 range: %d\n".format(p90 - p10))
        result.append("P75-P25 interquartile range: %d\n".format(p75 - p25))
        result.append("Magnitude band: %s\n".format(magnitudeBand))
        result.append("Bands are descriptive thresholds for this dataset, not predictive or validated classifications.\n")
    }

fun appendStep170SymmetryShiftBandDistribution(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 170: Symmetry Shift Band Distribution ---\n")
        val values170 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb) else null
        }
        if (values170.isEmpty()) {
            result.append("Band distribution unavailable: no valid observations.\n")
            return
        }
        val bands170 = listOf(
            "0-1 (Near-zero)" to values170.count { it <= 1 },
            "2-3 (Small)" to values170.count { it in 2..3 },
            "4-6 (Moderate)" to values170.count { it in 4..6 },
            "7+ (Higher)" to values170.count { it >= 7 }
        )
        result.append("Valid observations: %d\n".format(values170.size))
        bands170.forEach { (label, count) ->
            val share = count.toDouble() * 100.0 / values170.size
            result.append("%s: %d (%.1f%%)\n".format(label, count, share))
        }
        result.append("Band boundaries are descriptive and applied consistently to absolute shift values.\n")
    }

fun appendStep171SymmetryShiftDirectionSummary(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 171: Symmetry Shift Direction Summary ---\n")
        val shifts171 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) sb - sa else null
        }
        if (shifts171.isEmpty()) {
            result.append("Direction summary unavailable: no valid observations.\n")
            return
        }
        val negative171 = shifts171.count { it < 0 }
        val zero171 = shifts171.count { it == 0 }
        val positive171 = shifts171.count { it > 0 }
        val mean171 = shifts171.average()
        result.append("Valid signed observations: %d\n".format(shifts171.size))
        result.append("Negative shifts (B lower than A): %d (%.1f%%)\n".format(negative171, negative171 * 100.0 / shifts171.size))
        result.append("Zero shifts: %d (%.1f%%)\n".format(zero171, zero171 * 100.0 / shifts171.size))
        result.append("Positive shifts (B higher than A): %d (%.1f%%)\n".format(positive171, positive171 * 100.0 / shifts171.size))
        result.append("Mean signed shift (B-A): %.3f\n".format(mean171))
        result.append("Direction depends on pair ordering and is descriptive only.\n")
    }

fun appendStep172SignedShiftMagnitudeDistribution(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 172: Signed Shift Magnitude Distribution ---\n")
        val shifts172 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) sb - sa else null
        }
        if (shifts172.isEmpty()) {
            result.append("Signed magnitude distribution unavailable: no valid observations.\n")
            return
        }
        val bands172 = listOf(
            "Negative 1-3 (Small)" to shifts172.count { it in -3..-1 },
            "Negative 4-6 (Moderate)" to shifts172.count { it in -6..-4 },
            "Negative 7+ (Higher)" to shifts172.count { it <= -7 },
            "Zero" to shifts172.count { it == 0 },
            "Positive 1-3 (Small)" to shifts172.count { it in 1..3 },
            "Positive 4-6 (Moderate)" to shifts172.count { it in 4..6 },
            "Positive 7+ (Higher)" to shifts172.count { it >= 7 }
        )
        result.append("Valid signed observations: %d\n".format(shifts172.size))
        bands172.forEach { (label, count) ->
            result.append("%s: %d (%.1f%%)\n".format(label, count, count * 100.0 / shifts172.size))
        }
        result.append("Signed magnitude bands are descriptive, not predictive or validated.\n")
    }

fun appendStep173ShiftMagnitudeStatistics(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 173: Shift Magnitude Statistics ---\n")
        val shifts173 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) sb - sa else null
        }
        if (shifts173.isEmpty()) {
            result.append("Shift magnitude statistics unavailable: no valid observations.\n")
            return
        }
        val magnitudes173 = shifts173.map { kotlin.math.abs(it) }.sorted()
        val mean173 = magnitudes173.average()
        val median173 = if (magnitudes173.size % 2 == 1) magnitudes173[magnitudes173.size / 2].toDouble() else
            (magnitudes173[magnitudes173.size / 2 - 1] + magnitudes173[magnitudes173.size / 2]) / 2.0
        val max173 = magnitudes173.last()
        val zero173 = magnitudes173.count { it == 0 }
        result.append("Valid observations: %d\n".format(magnitudes173.size))
        result.append("Mean absolute shift: %.3f\n".format(mean173))
        result.append("Median absolute shift: %.3f\n".format(median173))
        result.append("Maximum absolute shift: %d\n".format(max173))
        result.append("Zero magnitude: %d (%.1f%%)\n".format(zero173, zero173 * 100.0 / magnitudes173.size))
        result.append("Absolute-shift statistics are descriptive only, not validated or predictive.\n")
    }

fun appendStep174ShiftMagnitudeDispersion(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 174: Shift Magnitude Dispersion ---\n")
        val magnitudes174 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sb - sa).toDouble() else null
        }.sorted()
        if (magnitudes174.isEmpty()) {
            result.append("Shift magnitude dispersion unavailable: no valid observations.\n")
            return
        }
        val mean174 = magnitudes174.average()
        val variance174 = magnitudes174.map { (it - mean174) * (it - mean174) }.average()
        val sd174 = kotlin.math.sqrt(variance174)
        fun percentile174(p: Double): Double {
            val index = (magnitudes174.size - 1) * p
            val lower = index.toInt()
            val upper = kotlin.math.ceil(index).toInt()
            if (lower == upper) return magnitudes174[lower]
            val weight = index - lower
            return magnitudes174[lower] * (1.0 - weight) + magnitudes174[upper] * weight
        }
        val q1_174 = percentile174(0.25)
        val q3_174 = percentile174(0.75)
        result.append("Valid observations: %d\n".format(magnitudes174.size))
        result.append("Population variance: %.3f\n".format(variance174))
        result.append("Population standard deviation: %.3f\n".format(sd174))
        result.append("Q1 absolute shift: %.3f\n".format(q1_174))
        result.append("Q3 absolute shift: %.3f\n".format(q3_174))
        result.append("Interquartile range (IQR): %.3f\n".format(q3_174 - q1_174))
        result.append("Dispersion metrics are descriptive only, not validated or predictive.\n")
    }

fun appendStep175ShiftMagnitudeRobustSpread(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 175: Robust Shift Magnitude Spread ---\n")
        val magnitudes175 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sb - sa).toDouble() else null
        }.sorted()
        if (magnitudes175.isEmpty()) {
            result.append("Robust spread analysis unavailable: no valid observations.\n")
            return
        }
        fun median175(values: List<Double>): Double {
            val sorted = values.sorted()
            val middle = sorted.size / 2
            return if (sorted.size % 2 == 0) (sorted[middle - 1] + sorted[middle]) / 2.0 else sorted[middle]
        }
        val median175Value = median175(magnitudes175)
        val deviations175 = magnitudes175.map { kotlin.math.abs(it - median175Value) }
        val mad175 = median175(deviations175)
        val min175 = magnitudes175.first()
        val max175 = magnitudes175.last()
        result.append("Valid observations: %d\n".format(magnitudes175.size))
        result.append("Median absolute shift: %.3f\n".format(median175Value))
        result.append("Median absolute deviation (MAD): %.3f\n".format(mad175))
        result.append("Magnitude range: %.3f to %.3f\n".format(min175, max175))
        result.append("Robust spread measures are descriptive only, not validated or predictive.\n")
    }

fun appendStep176ShiftDistributionShape(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 176: Shift Distribution Shape Analysis ---\n")
        val shifts176 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) (sb - sa).toDouble() else null
        }
        if (shifts176.size < 2) {
            result.append("Shape analysis unavailable: insufficient valid observations (need at least 2).\n")
            return
        }
        val mean176 = shifts176.average()
        val centered176 = shifts176.map { it - mean176 }
        val m2_176 = centered176.map { it * it }.average()
        if (m2_176 == 0.0) {
            result.append("Mean signed shift: %.3f\n".format(mean176))
            result.append("Skewness: undefined (zero variance)\n")
            result.append("Excess kurtosis: undefined (zero variance)\n")
            result.append("Shape indicators are descriptive only.\n")
            return
        }
        val m3_176 = centered176.map { it * it * it }.average()
        val m4_176 = centered176.map { it * it * it * it }.average()
        val skew176 = m3_176 / Math.pow(m2_176, 1.5)
        val kurtosis176 = m4_176 / (m2_176 * m2_176) - 3.0
        result.append("Valid observations: %d\n".format(shifts176.size))
        result.append("Mean signed shift: %.3f\n".format(mean176))
        result.append("Skewness: %.3f\n".format(skew176))
        result.append("Excess kurtosis: %.3f\n".format(kurtosis176))
        result.append("Positive/negative asymmetry indicator: %.3f\n".format(skew176))
        result.append("Shape indicators are descriptive only; not validated or predictive.\n")
    }

fun appendStep177ShiftDistributionShapeClassification(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 177: Shift Distribution Shape Classification ---\n")
        val shifts177 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) (sb - sa).toDouble() else null
        }
        if (shifts177.size < 3) {
            result.append("Classification unavailable: insufficient valid observations (need at least 3).\n")
            return
        }
        val mean177 = shifts177.average()
        val centered177 = shifts177.map { it - mean177 }
        val m2_177 = centered177.map { it * it }.average()
        if (m2_177 == 0.0) {
            result.append("Distribution: Constant / zero variance\n")
            result.append("Skewness classification: Undefined\n")
            result.append("Classification thresholds are descriptive conventions only.\n")
            return
        }
        val m3_177 = centered177.map { it * it * it }.average()
        val skew177 = m3_177 / Math.pow(m2_177, 1.5)
        val absSkew177 = kotlin.math.abs(skew177)
        val magnitudeLabel177 = when {
            absSkew177 < 0.5 -> "Approximately symmetric"
            absSkew177 < 1.0 -> "Moderate skew"
            else -> "High skew"
        }
        val directionLabel177 = when {
            skew177 > 0.0 -> "Right-skewed (positive)"
            skew177 < 0.0 -> "Left-skewed (negative)"
            else -> "No directional skew"
        }
        result.append("Valid observations: %d\n".format(shifts177.size))
        result.append("Skewness value: %.3f\n".format(skew177))
        result.append("Magnitude classification: %s\n".format(magnitudeLabel177))
        result.append("Direction classification: %s\n".format(directionLabel177))
        result.append("Convention: |skewness| < 0.5 approximately symmetric; 0.5–1 moderate; >= 1 high.\n")
        result.append("Classification is descriptive only; thresholds are not validated or predictive.\n")
    }

fun appendStep178ShiftKurtosisClassification(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 178: Shift Kurtosis Classification ---\n")
        val shifts178 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) (sb - sa).toDouble() else null
        }
        if (shifts178.size < 4) {
            result.append("Classification unavailable: insufficient valid observations (need at least 4).\n")
            return
        }
        val mean178 = shifts178.average()
        val centered178 = shifts178.map { it - mean178 }
        val m2_178 = centered178.map { it * it }.average()
        if (m2_178 == 0.0) {
            result.append("Distribution: Constant / zero variance\n")
            result.append("Kurtosis classification: Undefined\n")
            return
        }
        val m4_178 = centered178.map { it * it * it * it }.average()
        val excessKurtosis178 = m4_178 / (m2_178 * m2_178) - 3.0
        val classification178 = when {
            excessKurtosis178 < -0.5 -> "Lower-tail concentration indicator (platykurtic convention)"
            excessKurtosis178 > 0.5 -> "Higher-tail concentration indicator (leptokurtic convention)"
            else -> "Near-normal kurtosis convention (mesokurtic range)"
        }
        result.append("Valid observations: %d\n".format(shifts178.size))
        result.append("Excess kurtosis: %.3f\n".format(excessKurtosis178))
        result.append("Classification: %s\n".format(classification178))
        result.append("Convention: excess kurtosis below -0.5, above 0.5, or between; descriptive thresholds only.\n")
        result.append("This classification is descriptive and not validated or predictive.\n")
    }

fun appendStep179ShiftTailObservationRate(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 179: Shift Tail Observation Rate ---\n")
        val shifts179 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) (sb - sa).toDouble() else null
        }
        if (shifts179.size < 2) {
            result.append("Analysis unavailable: insufficient valid observations.\n")
            return
        }
        val mean179 = shifts179.average()
        val sd179 = kotlin.math.sqrt(shifts179.map { (it - mean179) * (it - mean179) }.average())
        result.append("Valid observations: %d\n".format(shifts179.size))
        result.append("Mean signed shift: %.3f\n".format(mean179))
        result.append("Standard deviation: %.3f\n".format(sd179))
        if (sd179 == 0.0) {
            result.append("Tail observations beyond 1 SD: 0 (constant values)\n")
            result.append("Tail observations beyond 2 SD: 0 (constant values)\n")
            return
        }
        val tail1_179 = shifts179.count { kotlin.math.abs(it - mean179) > sd179 }
        val tail2_179 = shifts179.count { kotlin.math.abs(it - mean179) > 2.0 * sd179 }
        result.append("Observations beyond 1 SD: %d (%.1f%%)\n".format(tail1_179, 100.0 * tail1_179 / shifts179.size))
        result.append("Observations beyond 2 SD: %d (%.1f%%)\n".format(tail2_179, 100.0 * tail2_179 / shifts179.size))
        result.append("Tail rates are descriptive summaries; no predictive or validated interpretation is implied.\n")
    }

fun appendStep180DirectionalTailRate(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 180: Directional Shift Tail Rates ---\n")
        val shifts180 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) (sb - sa).toDouble() else null
        }
        if (shifts180.size < 2) {
            result.append("Analysis unavailable: insufficient valid observations.\n")
            return
        }
        val mean180 = shifts180.average()
        val sd180 = kotlin.math.sqrt(shifts180.map { (it - mean180) * (it - mean180) }.average())
        result.append("Valid observations: %d\n".format(shifts180.size))
        result.append("Mean signed shift: %.3f\n".format(mean180))
        result.append("Standard deviation: %.3f\n".format(sd180))
        if (sd180 == 0.0) {
            result.append("Directional tails: none (constant values)\n")
            return
        }
        val upper1 = shifts180.count { it > mean180 + sd180 }
        val lower1 = shifts180.count { it < mean180 - sd180 }
        val upper2 = shifts180.count { it > mean180 + 2.0 * sd180 }
        val lower2 = shifts180.count { it < mean180 - 2.0 * sd180 }
        result.append("Upper tail beyond +1 SD: %d (%.1f%%)\n".format(upper1, 100.0 * upper1 / shifts180.size))
        result.append("Lower tail beyond -1 SD: %d (%.1f%%)\n".format(lower1, 100.0 * lower1 / shifts180.size))
        result.append("Upper tail beyond +2 SD: %d (%.1f%%)\n".format(upper2, 100.0 * upper2 / shifts180.size))
        result.append("Lower tail beyond -2 SD: %d (%.1f%%)\n".format(lower2, 100.0 * lower2 / shifts180.size))
        result.append("Directional tail rates are descriptive only; they are not predictive or validated.\n")
    }

fun appendStep181DirectionalTailImbalance(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 181: Directional Tail Imbalance ---\n")
        val shifts181 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) (sb - sa).toDouble() else null
        }
        if (shifts181.size < 2) {
            result.append("Analysis unavailable: insufficient valid observations.\n")
            return
        }
        val mean181 = shifts181.average()
        val sd181 = kotlin.math.sqrt(shifts181.map { (it - mean181) * (it - mean181) }.average())
        result.append("Valid observations: %d\n".format(shifts181.size))
        result.append("Mean signed shift: %.3f\n".format(mean181))
        result.append("Standard deviation: %.3f\n".format(sd181))
        if (sd181 == 0.0) {
            result.append("Tail imbalance: 0.0 percentage points (constant values)\n")
            result.append("Classification: Neutral\n")
            return
        }
        val upper1 = shifts181.count { it > mean181 + sd181 }
        val lower1 = shifts181.count { it < mean181 - sd181 }
        val upper2 = shifts181.count { it > mean181 + 2.0 * sd181 }
        val lower2 = shifts181.count { it < mean181 - 2.0 * sd181 }
        val rateUpper1 = 100.0 * upper1 / shifts181.size
        val rateLower1 = 100.0 * lower1 / shifts181.size
        val rateUpper2 = 100.0 * upper2 / shifts181.size
        val rateLower2 = 100.0 * lower2 / shifts181.size
        val imbalance1 = rateUpper1 - rateLower1
        val imbalance2 = rateUpper2 - rateLower2
        result.append("Upper tail (+1 SD): %d (%.1f%%)\n".format(upper1, rateUpper1))
        result.append("Lower tail (-1 SD): %d (%.1f%%)\n".format(lower1, rateLower1))
        result.append("Imbalance at 1 SD (upper minus lower): %.1f percentage points\n".format(imbalance1))
        result.append("Upper tail (+2 SD): %d (%.1f%%)\n".format(upper2, rateUpper2))
        result.append("Lower tail (-2 SD): %d (%.1f%%)\n".format(lower2, rateLower2))
        result.append("Imbalance at 2 SD (upper minus lower): %.1f percentage points\n".format(imbalance2))
        val classification181 = when {
            kotlin.math.abs(imbalance1) < 5.0 -> "Neutral (difference below 5 percentage points)"
            imbalance1 > 0.0 -> "Upper-dominant (descriptive)"
            else -> "Lower-dominant (descriptive)"
        }
        result.append("1 SD imbalance classification: %s\n".format(classification181))
        result.append("Tail imbalance is a descriptive comparison only; it is not predictive or validated.\n")
    }

fun appendStep182TailImbalanceConsistency(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 182: Tail Imbalance Consistency ---\n")
        val shifts182 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) (sb - sa).toDouble() else null
        }
        if (shifts182.size < 2) {
            result.append("Analysis unavailable: insufficient valid observations.\n")
            return
        }
        val mean182 = shifts182.average()
        val sd182 = kotlin.math.sqrt(shifts182.map { (it - mean182) * (it - mean182) }.average())
        if (sd182 == 0.0) {
            result.append("Tail imbalance consistency: neutral (constant observations).\n")
            return
        }
        val upper1 = shifts182.count { it > mean182 + sd182 }
        val lower1 = shifts182.count { it < mean182 - sd182 }
        val upper2 = shifts182.count { it > mean182 + 2.0 * sd182 }
        val lower2 = shifts182.count { it < mean182 - 2.0 * sd182 }
        val imbalance1 = 100.0 * (upper1 - lower1) / shifts182.size
        val imbalance2 = 100.0 * (upper2 - lower2) / shifts182.size
        result.append("1 SD imbalance: %.1f percentage points\n".format(imbalance1))
        result.append("2 SD imbalance: %.1f percentage points\n".format(imbalance2))
        val sameDirection182 = (imbalance1 > 0.0 && imbalance2 > 0.0) || (imbalance1 < 0.0 && imbalance2 < 0.0)
        val bothNearNeutral182 = kotlin.math.abs(imbalance1) < 5.0 && kotlin.math.abs(imbalance2) < 5.0
        val label182 = when {
            bothNearNeutral182 -> "Consistently near-neutral (descriptive)"
            sameDirection182 -> "Direction-consistent across thresholds (descriptive)"
            else -> "Threshold-direction differs or weak signal (descriptive)"
        }
        result.append("Consistency classification: %s\n".format(label182))
        result.append("This threshold comparison is descriptive only.\n")
    }

fun appendStep183RobustDispersionProfile(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 183: Robust Dispersion Profile ---\n")
        val shifts183 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) (sb - sa).toDouble() else null
        }
        if (shifts183.size < 2) {
            result.append("Analysis unavailable: insufficient valid observations.\n")
            return
        }
        val sorted183 = shifts183.sorted()
        fun median183(values: List<Double>): Double {
            val sorted = values.sorted()
            val n = sorted.size
            return if (n % 2 == 1) sorted[n / 2] else (sorted[n / 2 - 1] + sorted[n / 2]) / 2.0
        }
        val median183 = median183(sorted183)
        val deviations183 = sorted183.map { kotlin.math.abs(it - median183) }
        val mad183 = median183(deviations183)
        val mean183 = shifts183.average()
        val sd183 = kotlin.math.sqrt(shifts183.map { (it - mean183) * (it - mean183) }.average())
        val q1_183 = median183(sorted183.take(sorted183.size / 2))
        val q3_183 = median183(sorted183.drop((sorted183.size + 1) / 2))
        val iqr183 = q3_183 - q1_183
        result.append("Valid observations: %d\n".format(shifts183.size))
        result.append("Median signed shift: %.3f\n".format(median183))
        result.append("Median absolute deviation (MAD): %.3f\n".format(mad183))
        result.append("Interquartile range (IQR): %.3f\n".format(iqr183))
        result.append("Standard deviation: %.3f\n".format(sd183))
        val profile183 = when {
            sd183 == 0.0 -> "Constant observations"
            mad183 / sd183 < 0.5 -> "MAD relatively small compared with SD (descriptive)"
            mad183 / sd183 > 0.8 -> "MAD comparatively large relative to SD (descriptive)"
            else -> "Intermediate robust dispersion profile (descriptive)"
        }
        result.append("Dispersion profile: %s\n".format(profile183))
        result.append("Robust dispersion metrics are descriptive only, not predictive or validated.\n")
    }

fun appendStep184OutlierSensitivity(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 184: Outlier Sensitivity Analysis ---\n")
        val shifts184 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) (sb - sa).toDouble() else null
        }.sorted()
        if (shifts184.size < 4) {
            result.append("Analysis unavailable: insufficient valid observations.\n")
            return
        }
        fun median184(values: List<Double>): Double {
            val sorted = values.sorted()
            val n = sorted.size
            return if (n % 2 == 1) sorted[n / 2] else (sorted[n / 2 - 1] + sorted[n / 2]) / 2.0
        }
        val n184 = shifts184.size
        val q1_184 = median184(shifts184.take(n184 / 2))
        val q3_184 = median184(shifts184.drop((n184 + 1) / 2))
        val iqr184 = q3_184 - q1_184
        val lower184 = q1_184 - 1.5 * iqr184
        val upper184 = q3_184 + 1.5 * iqr184
        val flagged184 = shifts184.filter { it < lower184 || it > upper184 }
        val rawMean184 = shifts184.average()
        val trimCount184 = (n184 * 0.10).toInt().coerceAtMost((n184 - 1) / 2)
        val trimmed184 = shifts184.drop(trimCount184).dropLast(trimCount184)
        val trimmedMean184 = trimmed184.average()
        val winsor184 = shifts184.map { it.coerceIn(lower184, upper184) }
        val winsorMean184 = winsor184.average()
        result.append("Observations: %d\n".format(n184))
        result.append("IQR lower fence: %.3f | upper fence: %.3f\n".format(lower184, upper184))
        result.append("Flagged observations (IQR rule): %d\n".format(flagged184.size))
        result.append("Raw mean: %.3f\n".format(rawMean184))
        result.append("10%% trimmed mean: %.3f\n".format(trimmedMean184))
        result.append("Winsorized mean: %.3f\n".format(winsorMean184))
        val delta184 = kotlin.math.abs(rawMean184 - trimmedMean184)
        result.append("Raw vs trimmed mean difference: %.3f\n".format(delta184))
        val label184 = when {
            flagged184.isEmpty() -> "No IQR-rule outliers detected"
            delta184 < 0.5 -> "Mean appears relatively stable under trimming (descriptive)"
            else -> "Mean may be sensitive to extreme observations (descriptive)"
        }
        result.append("Sensitivity summary: %s\n".format(label184))
        result.append("Outlier flags are statistical markers only, not errors or predictive signals.\n")
    }

fun appendStep185LeaveOneOutStability(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 185: Leave-One-Out Stability ---\n")
        val shifts185 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) (sb - sa).toDouble() else null
        }
        if (shifts185.size < 4) {
            result.append("Analysis unavailable: insufficient valid observations.\n")
            return
        }
        val fullMean185 = shifts185.average()
        val leaveOutMeans185 = shifts185.indices.map { i ->
            shifts185.filterIndexed { index, _ -> index != i }.average()
        }
        val min185 = leaveOutMeans185.minOrNull() ?: fullMean185
        val max185 = leaveOutMeans185.maxOrNull() ?: fullMean185
        val range185 = max185 - min185
        val largestShift185 = leaveOutMeans185.map { kotlin.math.abs(it - fullMean185) }.maxOrNull() ?: 0.0
        val stability185 = when {
            range185 < 0.5 -> "Highly stable mean under single-observation removal (descriptive)"
            range185 < 1.5 -> "Moderately stable mean under single-observation removal (descriptive)"
            else -> "Mean shows sensitivity to individual observations (descriptive)"
        }
        result.append("Observations: %d\n".format(shifts185.size))
        result.append("Full-sample mean: %.3f\n".format(fullMean185))
        result.append("Leave-one-out mean range: %.3f to %.3f\n".format(min185, max185))
        result.append("Range width: %.3f\n".format(range185))
        result.append("Largest leave-one-out deviation: %.3f\n".format(largestShift185))
        result.append("Stability summary: %s\n".format(stability185))
        result.append("Leave-one-out stability is descriptive, not predictive or inferential validation.\n")
    }

fun appendStep186MeanUncertaintySummary(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 186: Mean Uncertainty Summary ---\n")
        val shifts186 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) (sb - sa).toDouble() else null
        }
        if (shifts186.size < 2) {
            result.append("Insufficient observations for uncertainty summary (need at least 2).\n")
            return
        }
        val n186 = shifts186.size
        val mean186 = shifts186.average()
        val variance186 = shifts186.sumOf { (it - mean186) * (it - mean186) } / (n186 - 1)
        val sd186 = kotlin.math.sqrt(variance186)
        val se186 = sd186 / kotlin.math.sqrt(n186.toDouble())
        val lower186 = mean186 - 1.96 * se186
        val upper186 = mean186 + 1.96 * se186
        result.append("Observations: %d\n".format(n186))
        result.append("Mean shift: %.3f\n".format(mean186))
        result.append("Standard deviation: %.3f\n".format(sd186))
        result.append("Standard error: %.3f\n".format(se186))
        result.append("Approximate 95%% interval (normal approximation): %.3f to %.3f\n".format(lower186, upper186))
        result.append("This interval is descriptive and relies on assumptions; it is not proof of significance or predictive validity.\n")
    }

fun appendStep187BootstrapMeanInterval(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 187: Bootstrap Mean Shift Interval ---\n")
        val shifts187 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) (sb - sa).toDouble() else null
        }
        if (shifts187.size < 3) {
            result.append("Insufficient observations for bootstrap summary (need at least 3).\n")
            return
        }
        val reps187 = 2000
        val random187 = kotlin.random.Random(187)
        val bootMeans187 = (0 until reps187).map {
            var total187 = 0.0
            repeat(shifts187.size) { total187 += shifts187[random187.nextInt(shifts187.size)] }
            total187 / shifts187.size
        }.sorted()
        val lowerIndex187 = (0.025 * (reps187 - 1)).toInt().coerceIn(0, reps187 - 1)
        val upperIndex187 = (0.975 * (reps187 - 1)).toInt().coerceIn(0, reps187 - 1)
        val lower187 = bootMeans187[lowerIndex187]
        val upper187 = bootMeans187[upperIndex187]
        result.append("Observations: %d\n".format(shifts187.size))
        result.append("Original mean shift: %.3f\n".format(shifts187.average()))
        result.append("Bootstrap resamples: %d\n".format(reps187))
        result.append("Approximate bootstrap 95%% interval: %.3f to %.3f\n".format(lower187, upper187))
        result.append("Bootstrap interval is descriptive; resampling assumptions and dependence between observations may affect interpretation.\n")
    }

fun appendStep188BootstrapMedianInterval(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 188: Bootstrap Median Shift Interval ---\n")
        val shifts188 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) (sb - sa).toDouble() else null
        }
        if (shifts188.size < 3) {
            result.append("Insufficient observations for bootstrap median summary (need at least 3).\n")
            return
        }
        fun median188(values: List<Double>): Double {
            val sorted = values.sorted()
            val n = sorted.size
            return if (n % 2 == 1) sorted[n / 2] else (sorted[n / 2 - 1] + sorted[n / 2]) / 2.0
        }
        val originalMedian188 = median188(shifts188)
        val reps188 = 2000
        val random188 = kotlin.random.Random(188)
        val bootstrapMedians188 = (0 until reps188).map {
            val sample188 = List(shifts188.size) { shifts188[random188.nextInt(shifts188.size)] }
            median188(sample188)
        }.sorted()
        val lowerIndex188 = (0.025 * (reps188 - 1)).toInt().coerceIn(0, reps188 - 1)
        val upperIndex188 = (0.975 * (reps188 - 1)).toInt().coerceIn(0, reps188 - 1)
        val lower188 = bootstrapMedians188[lowerIndex188]
        val upper188 = bootstrapMedians188[upperIndex188]
        result.append("Observations: %d\n".format(shifts188.size))
        result.append("Median shift: %.3f\n".format(originalMedian188))
        result.append("Bootstrap resamples: %d\n".format(reps188))
        result.append("Approximate 95%% bootstrap interval for median: %.3f to %.3f\n".format(lower188, upper188))
        val note188 = when {
            lower188 > 0.0 -> "Interval lies above zero (descriptive)"
            upper188 < 0.0 -> "Interval lies below zero (descriptive)"
            else -> "Interval includes zero (descriptive)"
        }
        result.append("Interval summary: %s\n".format(note188))
        result.append("Bootstrap interval is descriptive and does not establish predictive or causal validity.\n")
    }

fun appendStep189BootstrapMedianAbsoluteDeviation(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 189: Bootstrap Median Absolute Deviation Interval ---\n")
        val shifts189 = step67CrossShellEdges.mapNotNull { edge ->
            val a = step50CoreNumbers[edge.first]
            val b = step50CoreNumbers[edge.second]
            if (a != null && b != null) (b - a).toDouble() else null
        }
        if (shifts189.size < 3) {
            result.append("Insufficient observations for bootstrap MAD summary (need at least 3).\n")
            return
        }
        fun median189(values: List<Double>): Double {
            val sorted = values.sorted()
            val n = sorted.size
            return if (n % 2 == 1) sorted[n / 2] else (sorted[n / 2 - 1] + sorted[n / 2]) / 2.0
        }
        fun mad189(values: List<Double>): Double {
            val med = median189(values)
            return median189(values.map { kotlin.math.abs(it - med) })
        }
        val originalMad189 = mad189(shifts189)
        val reps189 = 2000
        val random189 = kotlin.random.Random(189)
        val bootstrapMads189 = (0 until reps189).map {
            val sample = List(shifts189.size) { shifts189[random189.nextInt(shifts189.size)] }
            mad189(sample)
        }.sorted()
        val lowerIndex189 = (0.025 * (reps189 - 1)).toInt().coerceIn(0, reps189 - 1)
        val upperIndex189 = (0.975 * (reps189 - 1)).toInt().coerceIn(0, reps189 - 1)
        val lower189 = bootstrapMads189[lowerIndex189]
        val upper189 = bootstrapMads189[upperIndex189]
        result.append("Observations: %d\n".format(shifts189.size))
        result.append("Median absolute deviation (MAD): %.3f\n".format(originalMad189))
        result.append("Bootstrap resamples: %d\n".format(reps189))
        result.append("Approximate 95%% bootstrap interval for MAD: %.3f to %.3f\n".format(lower189, upper189))
        result.append("MAD summarizes robust spread around the median; interval is descriptive, not predictive or causal.\n")
    }

fun appendStep190BootstrapIqrInterval(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 190: Bootstrap IQR Interval ---\n")
        val shifts190 = step67CrossShellEdges.mapNotNull { edge ->
            val a = step50CoreNumbers[edge.first]
            val b = step50CoreNumbers[edge.second]
            if (a != null && b != null) (b - a).toDouble() else null
        }
        if (shifts190.size < 3) {
            result.append("Insufficient observations for bootstrap IQR summary (need at least 3).\n")
            return
        }
        fun quantile190(values: List<Double>, p: Double): Double {
            val sorted = values.sorted()
            if (sorted.isEmpty()) return Double.NaN
            val position = p.coerceIn(0.0, 1.0) * (sorted.size - 1)
            val lower = position.toInt()
            val upper = kotlin.math.ceil(position).toInt()
            val fraction = position - lower
            return sorted[lower] * (1.0 - fraction) + sorted[upper] * fraction
        }
        fun iqr190(values: List<Double>): Double = quantile190(values, 0.75) - quantile190(values, 0.25)
        val originalIqr190 = iqr190(shifts190)
        val reps190 = 2000
        val random190 = kotlin.random.Random(190)
        val bootstrapIqr190 = (0 until reps190).map {
            val sample = List(shifts190.size) { shifts190[random190.nextInt(shifts190.size)] }
            iqr190(sample)
        }.sorted()
        val lowerIndex190 = (0.025 * (reps190 - 1)).toInt().coerceIn(0, reps190 - 1)
        val upperIndex190 = (0.975 * (reps190 - 1)).toInt().coerceIn(0, reps190 - 1)
        val lower190 = bootstrapIqr190[lowerIndex190]
        val upper190 = bootstrapIqr190[upperIndex190]
        result.append("Observations: %d\n".format(shifts190.size))
        result.append("IQR (75th percentile - 25th percentile): %.3f\n".format(originalIqr190))
        result.append("Bootstrap resamples: %d\n".format(reps190))
        result.append("Approximate 95%% bootstrap interval for IQR: %.3f to %.3f\n".format(lower190, upper190))
        result.append("IQR describes distribution spread; the bootstrap interval is descriptive and does not establish predictive or causal validity.\n")
    }

fun appendStep191BootstrapTrimmedMeanInterval(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 191: Bootstrap Trimmed Mean Interval ---\n")
        val shifts191 = step67CrossShellEdges.mapNotNull { edge ->
            val a = step50CoreNumbers[edge.first]
            val b = step50CoreNumbers[edge.second]
            if (a != null && b != null) (b - a).toDouble() else null
        }
        if (shifts191.size < 5) {
            result.append("Insufficient observations for bootstrap trimmed-mean summary (need at least 5).\n")
            return
        }
        fun trimmedMean191(values: List<Double>): Double {
            val sorted = values.sorted()
            val trimCount = (sorted.size * 0.10).toInt()
            val kept = sorted.subList(trimCount, sorted.size - trimCount)
            return if (kept.isEmpty()) sorted.average() else kept.average()
        }
        val original191 = trimmedMean191(shifts191)
        val reps191 = 2000
        val random191 = kotlin.random.Random(191)
        val bootstrap191 = (0 until reps191).map {
            val sample = List(shifts191.size) { shifts191[random191.nextInt(shifts191.size)] }
            trimmedMean191(sample)
        }.sorted()
        val lowerIndex191 = (0.025 * (reps191 - 1)).toInt().coerceIn(0, reps191 - 1)
        val upperIndex191 = (0.975 * (reps191 - 1)).toInt().coerceIn(0, reps191 - 1)
        val lower191 = bootstrap191[lowerIndex191]
        val upper191 = bootstrap191[upperIndex191]
        result.append("Observations: %d\n".format(shifts191.size))
        result.append("10% trimmed mean shift: %.3f\n".format(original191))
        result.append("Bootstrap resamples: %d\n".format(reps191))
        result.append("Approximate 95%% bootstrap interval: %.3f to %.3f\n".format(lower191, upper191))
        val summary191 = when {
            lower191 > 0.0 -> "Interval lies above zero (descriptive)"
            upper191 < 0.0 -> "Interval lies below zero (descriptive)"
            else -> "Interval includes zero (descriptive)"
        }
        result.append("Interval summary: %s\n".format(summary191))
        result.append("Trimmed mean reduces sensitivity to extremes; interval is descriptive and does not establish predictive or causal validity.\n")
    }

fun appendStep192BootstrapWinsorizedMeanInterval(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 192: Bootstrap Winsorized Mean Interval ---\n")
        val shifts192 = step67CrossShellEdges.mapNotNull { edge ->
            val a = step50CoreNumbers[edge.first]
            val b = step50CoreNumbers[edge.second]
            if (a != null && b != null) (b - a).toDouble() else null
        }
        if (shifts192.size < 5) {
            result.append("Insufficient observations for bootstrap winsorized-mean summary (need at least 5).\n")
            return
        }
        val sorted192 = shifts192.sorted()
        fun winsorizedMean192(values: List<Double>): Double {
            if (values.isEmpty()) return Double.NaN
            val sorted = values.sorted()
            val trim = (sorted.size * 0.10).toInt().coerceAtMost((sorted.size - 1) / 2)
            val lower = sorted[trim]
            val upper = sorted[sorted.size - 1 - trim]
            return values.map { it.coerceIn(lower, upper) }.average()
        }
        val observed192 = winsorizedMean192(shifts192)
        val reps192 = 2000
        val random192 = kotlin.random.Random(192)
        val boot192 = (0 until reps192).map {
            val sample = List(shifts192.size) { shifts192[random192.nextInt(shifts192.size)] }
            winsorizedMean192(sample)
        }.sorted()
        val lo192 = boot192[(0.025 * (reps192 - 1)).toInt().coerceIn(0, reps192 - 1)]
        val hi192 = boot192[(0.975 * (reps192 - 1)).toInt().coerceIn(0, reps192 - 1)]
        result.append("Observations: %d\n".format(shifts192.size))
        result.append("Winsorization: 10% tails, capped at empirical cut points\n")
        result.append("Winsorized mean shift: %.3f\n".format(observed192))
        result.append("Bootstrap resamples: %d\n".format(reps192))
        result.append("Approximate 95%% bootstrap interval: %.3f to %.3f\n".format(lo192, hi192))
        val interpretation192 = when {
            lo192 > 0.0 -> "Interval lies above zero (descriptive)"
            hi192 < 0.0 -> "Interval lies below zero (descriptive)"
            else -> "Interval includes zero (descriptive)"
        }
        result.append("Interval summary: %s\n".format(interpretation192))
        result.append("Winsorization caps extreme values; this interval is descriptive and does not establish predictive or causal validity.\n")
    }

fun appendStep193BootstrapShiftVariance(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 193: Bootstrap Shift Variance Interval ---\n")
        val shifts193 = step67CrossShellEdges.mapNotNull { edge ->
            val a = step50CoreNumbers[edge.first]
            val b = step50CoreNumbers[edge.second]
            if (a != null && b != null) (b - a).toDouble() else null
        }
        if (shifts193.size < 5) {
            result.append("Insufficient observations for bootstrap variance summary (need at least 5).\n")
            return
        }
        fun variance193(values: List<Double>): Double {
            if (values.size < 2) return Double.NaN
            val mean = values.average()
            return values.sumOf { (it - mean) * (it - mean) } / (values.size - 1)
        }
        val observed193 = variance193(shifts193)
        val reps193 = 2000
        val random193 = kotlin.random.Random(193)
        val boot193 = (0 until reps193).map {
            val sample = List(shifts193.size) { shifts193[random193.nextInt(shifts193.size)] }
            variance193(sample)
        }.filter { it.isFinite() }.sorted()
        if (boot193.isEmpty()) {
            result.append("Bootstrap variance estimates unavailable.\n")
            return
        }
        val loIndex193 = (0.025 * (boot193.size - 1)).toInt().coerceIn(0, boot193.size - 1)
        val hiIndex193 = (0.975 * (boot193.size - 1)).toInt().coerceIn(0, boot193.size - 1)
        val lo193 = boot193[loIndex193]
        val hi193 = boot193[hiIndex193]
        result.append("Observations: %d\n".format(shifts193.size))
        result.append("Sample shift variance: %.3f\n".format(observed193))
        result.append("Bootstrap resamples: %d\n".format(reps193))
        result.append("Approximate 95%% bootstrap interval for variance: %.3f to %.3f\n".format(lo193, hi193))
        result.append("Variance interval summarizes descriptive dispersion uncertainty; it is not predictive or causal evidence.\n")
    }

fun appendStep194BootstrapShiftSdInterval(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 194: Bootstrap Shift SD Interval ---\n")
        val shifts194 = step67CrossShellEdges.mapNotNull { edge ->
            val a = step50CoreNumbers[edge.first]
            val b = step50CoreNumbers[edge.second]
            if (a != null && b != null) (b - a).toDouble() else null
        }
        if (shifts194.size < 5) {
            result.append("Insufficient observations for bootstrap SD summary (need at least 5).\n")
            return
        }
        fun sd194(values: List<Double>): Double {
            if (values.size < 2) return Double.NaN
            val mean = values.average()
            val variance = values.sumOf { (it - mean) * (it - mean) } / (values.size - 1)
            return kotlin.math.sqrt(variance)
        }
        val observed194 = sd194(shifts194)
        val reps194 = 2000
        val random194 = kotlin.random.Random(194)
        val boot194 = (0 until reps194).map {
            val sample = List(shifts194.size) { shifts194[random194.nextInt(shifts194.size)] }
            sd194(sample)
        }.filter { it.isFinite() }.sorted()
        if (boot194.isEmpty()) {
            result.append("Bootstrap SD estimates unavailable.\n")
            return
        }
        val loIndex194 = (0.025 * (boot194.size - 1)).toInt().coerceIn(0, boot194.size - 1)
        val hiIndex194 = (0.975 * (boot194.size - 1)).toInt().coerceIn(0, boot194.size - 1)
        val lo194 = boot194[loIndex194]
        val hi194 = boot194[hiIndex194]
        result.append("Observations: %d\n".format(shifts194.size))
        result.append("Sample shift SD: %.3f\n".format(observed194))
        result.append("Bootstrap resamples: %d\n".format(reps194))
        result.append("Approximate 95%% bootstrap interval for SD: %.3f to %.3f\n".format(lo194, hi194))
        result.append("SD interval summarizes descriptive spread uncertainty; it is not predictive or causal evidence.\n")
    }

fun appendStep195BootstrapShiftSkewnessInterval(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 195: Bootstrap Shift Skewness Interval ---\n")
        val shifts195 = step67CrossShellEdges.mapNotNull { edge ->
            val a = step50CoreNumbers[edge.first]
            val b = step50CoreNumbers[edge.second]
            if (a != null && b != null) (b - a).toDouble() else null
        }
        if (shifts195.size < 5) {
            result.append("Insufficient observations for bootstrap skewness summary (need at least 5).\n")
            return
        }
        fun skewness195(values: List<Double>): Double {
            if (values.size < 3) return Double.NaN
            val mean = values.average()
            val m2 = values.sumOf { (it - mean) * (it - mean) } / values.size
            if (m2 <= 0.0) return Double.NaN
            val m3 = values.sumOf { (it - mean) * (it - mean) * (it - mean) } / values.size
            return m3 / (m2 * kotlin.math.sqrt(m2))
        }
        val observed195 = skewness195(shifts195)
        val reps195 = 2000
        val random195 = kotlin.random.Random(195)
        val boot195 = (0 until reps195).map {
            val sample = List(shifts195.size) { shifts195[random195.nextInt(shifts195.size)] }
            skewness195(sample)
        }.filter { it.isFinite() }.sorted()
        if (boot195.isEmpty() || !observed195.isFinite()) {
            result.append("Bootstrap skewness estimates unavailable (distribution may be constant).\n")
            return
        }
        val loIndex195 = (0.025 * (boot195.size - 1)).toInt().coerceIn(0, boot195.size - 1)
        val hiIndex195 = (0.975 * (boot195.size - 1)).toInt().coerceIn(0, boot195.size - 1)
        val lo195 = boot195[loIndex195]
        val hi195 = boot195[hiIndex195]
        result.append("Observations: %d\n".format(shifts195.size))
        result.append("Sample shift skewness: %.3f\n".format(observed195))
        result.append("Bootstrap resamples: %d\n".format(reps195))
        result.append("Approximate 95%% bootstrap interval for skewness: %.3f to %.3f\n".format(lo195, hi195))
        result.append("Skewness interval describes asymmetry uncertainty; it is not predictive or causal evidence.\n")
    }

fun appendSteps196To200(
        result: StringBuilder, core: Map<String, Int>, edges: List<Pair<String, String>>
    ) {
        appendStep196BootstrapKurtosis(result, core, edges)
        appendStep197BootstrapRange(result, core, edges)
        appendStep198PositiveShiftRate(result, core, edges)
        appendStep199BootstrapAbsoluteMean(result, core, edges)
        appendStep200IntegratedShiftProfile(result, core, edges)
    }

fun appendStep196BootstrapKurtosis(result: StringBuilder, core: Map<String, Int>, edges: List<Pair<String, String>>) {
        result.append("\n--- Step 196: Bootstrap Shift Kurtosis Interval ---\n")
        val values = shiftValues196(edges, core)
        fun kurt(v: List<Double>): Double {
            if (v.size < 4) return Double.NaN
            val m = v.average(); val m2 = v.sumOf { (it-m)*(it-m) } / v.size
            if (m2 <= 0.0) return Double.NaN
            val m4 = v.sumOf { (it-m)*(it-m)*(it-m)*(it-m) } / v.size
            return m4 / (m2*m2) - 3.0
        }
        if (values.size < 5) { result.append("Insufficient observations (need at least 5).\n"); return }
        val observed = kurt(values); val rng = kotlin.random.Random(196); val reps = 2000
        val boot = (0 until reps).map { kurt(List(values.size) { values[rng.nextInt(values.size)] }) }.filter { it.isFinite() }.sorted()
        if (!observed.isFinite() || boot.isEmpty()) { result.append("Kurtosis estimates unavailable (distribution may be constant).\n"); return }
        val lo = boot[(0.025*(boot.size-1)).toInt().coerceIn(0,boot.size-1)]; val hi = boot[(0.975*(boot.size-1)).toInt().coerceIn(0,boot.size-1)]
        result.append("Observations: %d\nExcess kurtosis: %.3f\nBootstrap resamples: %d\nApproximate 95%% interval: %.3f to %.3f\n".format(values.size,observed,reps,lo,hi))
        result.append("Kurtosis describes tail shape; this interval is descriptive only.\n")
    }

fun appendStep197BootstrapRange(result: StringBuilder, core: Map<String, Int>, edges: List<Pair<String, String>>) {
        result.append("\n--- Step 197: Bootstrap Shift Range Interval ---\n")
        val values = shiftValues196(edges, core)
        if (values.size < 5) { result.append("Insufficient observations (need at least 5).\n"); return }
        fun range(v: List<Double>) = v.maxOrNull()!! - v.minOrNull()!!
        val observed = range(values); val rng = kotlin.random.Random(197); val reps = 2000
        val boot = (0 until reps).map { range(List(values.size) { values[rng.nextInt(values.size)] }) }.sorted()
        val lo = boot[(0.025*(reps-1)).toInt()]; val hi = boot[(0.975*(reps-1)).toInt()]
        result.append("Observations: %d\nShift range: %.3f\nBootstrap resamples: %d\nApproximate 95%% interval: %.3f to %.3f\n".format(values.size,observed,reps,lo,hi))
        result.append("Range reflects observed extremes and may be sensitive to sample size.\n")
    }

fun appendStep198PositiveShiftRate(result: StringBuilder, core: Map<String, Int>, edges: List<Pair<String, String>>) {
        result.append("\n--- Step 198: Positive / Negative / Zero Shift Rate ---\n")
        val values = shiftValues196(edges, core); if (values.isEmpty()) { result.append("No valid observations.\n"); return }
        val pos = values.count { it > 0 }; val neg = values.count { it < 0 }; val zero = values.count { it == 0.0 }; val n = values.size
        result.append("Observations: %d\nPositive shifts: %d (%.1f%%)\nNegative shifts: %d (%.1f%%)\nZero shifts: %d (%.1f%%)\n".format(n,pos,100.0*pos/n,neg,100.0*neg/n,zero,100.0*zero/n))
        result.append("Directional rates are descriptive and do not establish causality.\n")
    }

fun appendStep199BootstrapAbsoluteMean(result: StringBuilder, core: Map<String, Int>, edges: List<Pair<String, String>>) {
        result.append("\n--- Step 199: Bootstrap Mean Absolute Shift Interval ---\n")
        val values = shiftValues196(edges, core).map { kotlin.math.abs(it) }; if (values.size < 5) { result.append("Insufficient observations (need at least 5).\n"); return }
        val observed = values.average(); val rng = kotlin.random.Random(199); val reps = 2000
        val boot = (0 until reps).map { List(values.size) { values[rng.nextInt(values.size)] }.average() }.sorted()
        val lo = boot[(0.025*(reps-1)).toInt()]; val hi = boot[(0.975*(reps-1)).toInt()]
        result.append("Observations: %d\nMean absolute shift: %.3f\nBootstrap resamples: %d\nApproximate 95%% interval: %.3f to %.3f\n".format(values.size,observed,reps,lo,hi))
        result.append("Absolute shift measures magnitude without direction; descriptive only.\n")
    }

fun appendStep200IntegratedShiftProfile(result: StringBuilder, core: Map<String, Int>, edges: List<Pair<String, String>>) {
        result.append("\n=============================\nSTEP 200 - INTEGRATED CROSS-SHELL SHIFT PROFILE\n=============================\n")
        val values = shiftValues196(edges, core); if (values.isEmpty()) { result.append("No valid shift observations.\n"); return }
        val mean = values.average(); val sorted = values.sorted(); val med = if (sorted.size % 2 == 1) sorted[sorted.size/2] else (sorted[sorted.size/2-1]+sorted[sorted.size/2])/2.0
        val sd = if (values.size > 1) kotlin.math.sqrt(values.sumOf { (it-mean)*(it-mean) }/(values.size-1)) else 0.0
        result.append("Observations: %d\nMean shift: %.3f\nMedian shift: %.3f\nSD: %.3f\nMean absolute shift: %.3f\nPositive share: %.1f%%\nNegative share: %.1f%%\nZero share: %.1f%%\n".format(values.size,mean,med,sd,values.map { kotlin.math.abs(it) }.average(),100.0*values.count { it>0 }/values.size,100.0*values.count { it<0 }/values.size,100.0*values.count { it==0.0 }/values.size))
        result.append("Integrated profile consolidates descriptive measures; it is not predictive, causal, or scientific validation.\n")
    }

private fun shiftValues196(edges: List<Pair<String, String>>, core: Map<String, Int>): List<Double> =
        edges.mapNotNull { (a, b) -> val x = core[a]; val y = core[b]; if (x != null && y != null) (y - x).toDouble() else null }

}
