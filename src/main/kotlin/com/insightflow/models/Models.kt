package com.insightflow.models

import kotlinx.serialization.Serializable

@Serializable
data class DataPoint(
    val id: String,
    val dataset: String,
    val metric: String,
    val value: Double,
    val timestamp: Long,
    val labels: Map<String, String> = emptyMap()
)

@Serializable
data class Dataset(
    val id: String,
    val name: String,
    val description: String = "",
    val points: MutableList<DataPoint> = mutableListOf(),
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
data class QueryResult(
    val query: String,
    val filters: Map<String, String>,
    val results: List<DataPoint>,
    val count: Int
)

@Serializable
data class TrendResult(
    val metric: String,
    val direction: String, // "up", "down", "stable"
    val slope: Double,
    val confidence: Double,
    val periodStart: Long,
    val periodEnd: Long
)

@Serializable
data class Summary(
    val metric: String,
    val count: Int,
    val min: Double,
    val max: Double,
    val mean: Double,
    val median: Double,
    val stdDev: Double
)

@Serializable
data class AnalyticsReport(
    val id: String,
    val title: String,
    val datasets: List<String>,
    val summaries: List<Summary>,
    val trends: List<TrendResult>,
    val generatedAt: Long = System.currentTimeMillis()
)

@Serializable
data class StatsData(
    val totalDatasets: Int,
    val totalPoints: Int,
    val totalReports: Int
)

// Request DTOs
@Serializable
data class CreateDatasetRequest(
    val name: String,
    val description: String = ""
)

@Serializable
data class AddPointsRequest(
    val points: List<DataPointInput>
)

@Serializable
data class DataPointInput(
    val metric: String,
    val value: Double,
    val timestamp: Long = System.currentTimeMillis(),
    val labels: Map<String, String> = emptyMap()
)

@Serializable
data class QueryRequest(
    val query: String
)

@Serializable
data class TrendRequest(
    val metric: String,
    val datasetId: String? = null
)

@Serializable
data class ReportRequest(
    val title: String,
    val datasetIds: List<String>
)
