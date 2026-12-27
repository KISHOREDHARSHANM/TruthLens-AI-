package com.example.data.ai

import com.example.ml.MlAnalysisOutput

data class AiInsightResponse(
    val summary: String,
    val isPlaceholder: Boolean,
    val providerNotice: String
)

/**
 * Abstraction for optional cloud AI deep semantic explanations.
 * All AI calls route through this single boundary so Firebase AI Logic
 * can be connected cleanly if the user enables Firebase in the future.
 */
interface AiRepository {
    val isCloudAiEnabled: Boolean
    suspend fun generateDeepExplanation(output: MlAnalysisOutput): AiInsightResponse
}

/**
 * Placeholder implementation used when Firebase setup is declined.
 * Never fabricates live Gemini API output or embeds API keys.
 */
class PlaceholderAiRepository : AiRepository {
    override val isCloudAiEnabled: Boolean = false

    override suspend fun generateDeepExplanation(output: MlAnalysisOutput): AiInsightResponse {
        val indicatorCount = output.indicators.size
        val sampleText = buildString {
            append("[Sample Placeholder — Cloud AI Inactive]\n")
            append("Deep Gemini semantic claim decomposition is unavailable until Firebase AI Logic is enabled. ")
            append("Your on-device ${output.selectedModel.displayName} result (${output.classification.label}, ")
            append("${Math.round(output.modelConfidence * 100)}% model confidence) and $indicatorCount linguistic ")
            append("indicator(s) above were genuinely computed locally on your device. ")
            append("To cross-check factual claims right now, verify named entities, dates, and cited records using the Source Explorer.")
        }
        return AiInsightResponse(
            summary = sampleText,
            isPlaceholder = true,
            providerNotice = "Cloud AI deep explanations require Firebase AI Logic. Enable Firebase to connect live Gemini analysis."
        )
    }
}
