package com.tamilnature.ephemeratest

import org.junit.Assert.assertTrue
import org.junit.Test

class BhavaAllAnalysisEnginesIntegrationTest {

    @Test
    fun allExtractedAnalysisBatchesExecuteTogetherWithValidInput() {
        val core = linkedMapOf(
            "A" to 10, "B" to 14, "C" to 7, "D" to 19,
            "E" to 5, "F" to 12, "G" to 16, "H" to 8
        )
        val edges = listOf(
            "A" to "B", "A" to "C", "B" to "D", "C" to "D",
            "D" to "E", "E" to "F", "F" to "G", "G" to "H",
            "H" to "A", "B" to "F", "C" to "G", "E" to "H"
        )
        val report = StringBuilder()

        BhavaGlobalShellInteractionEngine.appendStep70Analysis(report, core, edges)
        BhavaShellShiftBatch201To210Engine.appendSteps201To210(report, core, edges)
        BhavaShellExtendedAnalysisBatch211To310Engine.appendSteps211To310(report, core, edges)
        BhavaShellExtendedProfileBatch311To410Engine.appendSteps311To410(report, core, edges)
        BhavaShellExtendedReviewBatch411To510Engine.appendSteps411To510(report, core, edges)
        BhavaShellDataQualityBatch511To610Engine.appendSteps511To610(report, core, edges)
        BhavaShellIntegratedRobustnessBatch611To710Engine.appendSteps611To710(report, core, edges)
        BhavaShellRobustnessBatch711To810Engine.appendSteps711To810(report, core, edges)
        BhavaShellComparativeReviewBatch811To910Engine.appendSteps811To910(report, core, edges)
        BhavaShellDataInterpretationBatch911To1010Engine.appendSteps911To1010(report, core, edges)
        BhavaShellValidationBatch1011To1110Engine.appendSteps1011To1110(report, core, edges)
        BhavaShellCrossCheckBatch1111To1210Engine.appendSteps1111To1210(report, core, edges)
        BhavaShellAdvancedValidationBatch1211To1310Engine.appendSteps1211To1310(report, core, edges)
        BhavaShellModuleIntegrationBatch1311To1410Engine.appendSteps1311To1410(report, core, edges)
        BhavaShellReliabilityBatch1411To1510Engine.appendSteps1411To1510(report, core, edges)
        BhavaShellMegaAnalysisBatch1511To2510Engine.appendSteps1511To2510(report, core, edges)
        BhavaShellExtendedDescriptiveBatch2511To3510Engine.appendSteps2511To3510(report, core, edges)
        BhavaShellIntegratedDescriptiveBatch3511To4510Engine.appendSteps3511To4510(report, core, edges)
        BhavaShellFinalDescriptiveBatch4511To5000Engine.appendSteps4511To5000(report, core, edges)

        val output = report.toString()
        val expectedMarkers = listOf(
            "STEPS 201", "STEPS 211", "STEPS 311", "STEPS 411",
            "STEPS 511", "STEPS 611", "Step 711", "Step 811",
            "Step 911", "Step 1011", "Step 1111", "Step 1211",
            "Step 1311", "Step 1411", "Step 1511", "Step 2511",
            "Step 3511", "Step 4511"
        )
        expectedMarkers.forEach { marker ->
            assertTrue("Missing report marker: $marker", output.contains(marker, ignoreCase = true))
        }
        assertTrue("Combined report should not be empty", output.isNotBlank())
    }

    @Test
    fun allExtractedAnalysisBatchesHandleEmptyInputTogether() {
        val core = emptyMap<String, Int>()
        val edges = emptyList<Pair<String, String>>()
        val report = StringBuilder()

        BhavaGlobalShellInteractionEngine.appendStep70Analysis(report, core, edges)
        BhavaShellShiftBatch201To210Engine.appendSteps201To210(report, core, edges)
        BhavaShellExtendedAnalysisBatch211To310Engine.appendSteps211To310(report, core, edges)
        BhavaShellExtendedProfileBatch311To410Engine.appendSteps311To410(report, core, edges)
        BhavaShellExtendedReviewBatch411To510Engine.appendSteps411To510(report, core, edges)
        BhavaShellDataQualityBatch511To610Engine.appendSteps511To610(report, core, edges)
        BhavaShellIntegratedRobustnessBatch611To710Engine.appendSteps611To710(report, core, edges)
        BhavaShellRobustnessBatch711To810Engine.appendSteps711To810(report, core, edges)
        BhavaShellComparativeReviewBatch811To910Engine.appendSteps811To910(report, core, edges)
        BhavaShellDataInterpretationBatch911To1010Engine.appendSteps911To1010(report, core, edges)
        BhavaShellValidationBatch1011To1110Engine.appendSteps1011To1110(report, core, edges)
        BhavaShellCrossCheckBatch1111To1210Engine.appendSteps1111To1210(report, core, edges)
        BhavaShellAdvancedValidationBatch1211To1310Engine.appendSteps1211To1310(report, core, edges)
        BhavaShellModuleIntegrationBatch1311To1410Engine.appendSteps1311To1410(report, core, edges)
        BhavaShellReliabilityBatch1411To1510Engine.appendSteps1411To1510(report, core, edges)
        BhavaShellMegaAnalysisBatch1511To2510Engine.appendSteps1511To2510(report, core, edges)
        BhavaShellExtendedDescriptiveBatch2511To3510Engine.appendSteps2511To3510(report, core, edges)
        BhavaShellIntegratedDescriptiveBatch3511To4510Engine.appendSteps3511To4510(report, core, edges)
        BhavaShellFinalDescriptiveBatch4511To5000Engine.appendSteps4511To5000(report, core, edges)

        assertTrue("Empty-input report should contain safe fallback messages", report.isNotBlank())
    }
}
