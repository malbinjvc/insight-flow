package com.insightflow.services

import com.insightflow.models.*

/**
 * Interface for AI-powered analysis client.
 */
interface ClaudeClient {
    fun analyze(prompt: String): String
    fun summarizeData(points: List<DataPoint>): String
    fun explainTrend(trend: TrendResult): String
    fun getCallCount(): Int
}

/**
 * Mock implementation of ClaudeClient that returns deterministic responses.
 * Useful for testing and development without requiring an actual API key.
 */
class MockClaudeClient : ClaudeClient {
    private var callCount = 0
    private val callLog = mutableListOf<String>()

    override fun analyze(prompt: String): String {
        callCount++
        callLog.add("analyze: $prompt")

        return when {
            prompt.contains("trend", ignoreCase = true) ->
                "Analysis: The data shows a notable trend pattern. Further investigation recommended."
            prompt.contains("anomal", ignoreCase = true) ->
                "Analysis: Potential anomalies detected in the dataset. Review outlier values."
            prompt.contains("summar", ignoreCase = true) ->
                "Analysis: The dataset exhibits standard distribution patterns with moderate variance."
            prompt.contains("predict", ignoreCase = true) ->
                "Analysis: Based on current patterns, values are expected to continue their trajectory."
            else ->
                "Analysis: Data reviewed. Key insights extracted from ${prompt.length} character prompt."
        }
    }

    override fun summarizeData(points: List<DataPoint>): String {
        callCount++
        callLog.add("summarizeData: ${points.size} points")

        if (points.isEmpty()) {
            return "No data points to summarize."
        }

        val metrics = points.map { it.metric }.distinct()
        val avgValue = points.map { it.value }.average()
        return "Summary: Analyzed ${points.size} data points across ${metrics.size} metric(s). " +
                "Average value: %.2f. Metrics: ${metrics.joinToString(", ")}.".format(avgValue)
    }

    override fun explainTrend(trend: TrendResult): String {
        callCount++
        callLog.add("explainTrend: ${trend.metric}")

        return when (trend.direction) {
            "up" -> "The metric '${trend.metric}' shows an upward trend with slope ${trend.slope}. " +
                    "This indicates growth with ${(trend.confidence * 100).toInt()}% confidence."
            "down" -> "The metric '${trend.metric}' shows a downward trend with slope ${trend.slope}. " +
                    "This indicates decline with ${(trend.confidence * 100).toInt()}% confidence."
            else -> "The metric '${trend.metric}' remains stable. No significant directional change detected."
        }
    }

    override fun getCallCount(): Int = callCount

    fun getCallLog(): List<String> = callLog.toList()

    fun reset() {
        callCount = 0
        callLog.clear()
    }
}
