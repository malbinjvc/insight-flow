package com.insightflow.services

import com.insightflow.models.*
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.sqrt

class ReportService(
    private val datasetService: DatasetService,
    private val trendService: TrendService
) {
    private val reports = ConcurrentHashMap<String, AnalyticsReport>()

    fun generateReport(request: ReportRequest): AnalyticsReport? {
        val datasets = request.datasetIds.mapNotNull { datasetService.getById(it) }
        if (datasets.isEmpty()) return null

        val allPoints = datasets.flatMap { it.points }
        val metrics = allPoints.map { it.metric }.distinct()

        val summaries = metrics.map { metric ->
            computeSummary(metric, allPoints.filter { it.metric == metric })
        }

        val trends = metrics.mapNotNull { metric ->
            trendService.detectTrendFromPoints(metric, allPoints)
        }

        val report = AnalyticsReport(
            id = UUID.randomUUID().toString().take(8),
            title = request.title,
            datasets = request.datasetIds,
            summaries = summaries,
            trends = trends
        )

        reports[report.id] = report
        return report
    }

    fun getAll(): List<AnalyticsReport> = reports.values.toList()

    fun getById(id: String): AnalyticsReport? = reports[id]

    fun count(): Int = reports.size

    fun clear() {
        reports.clear()
    }

    fun computeSummary(metric: String, points: List<DataPoint>): Summary {
        if (points.isEmpty()) {
            return Summary(
                metric = metric,
                count = 0,
                min = 0.0,
                max = 0.0,
                mean = 0.0,
                median = 0.0,
                stdDev = 0.0
            )
        }

        val values = points.map { it.value }.sorted()
        val count = values.size
        val min = values.first()
        val max = values.last()
        val mean = values.average()
        val median = if (count % 2 == 0) {
            (values[count / 2 - 1] + values[count / 2]) / 2.0
        } else {
            values[count / 2]
        }
        val variance = values.map { (it - mean) * (it - mean) }.average()
        val stdDev = sqrt(variance)

        return Summary(
            metric = metric,
            count = count,
            min = roundTo(min, 4),
            max = roundTo(max, 4),
            mean = roundTo(mean, 4),
            median = roundTo(median, 4),
            stdDev = roundTo(stdDev, 4)
        )
    }

    private fun roundTo(value: Double, decimals: Int): Double {
        var multiplier = 1.0
        repeat(decimals) { multiplier *= 10 }
        return kotlin.math.round(value * multiplier) / multiplier
    }
}
