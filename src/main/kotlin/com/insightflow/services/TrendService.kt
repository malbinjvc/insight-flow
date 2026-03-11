package com.insightflow.services

import com.insightflow.models.*
import kotlin.math.abs
import kotlin.math.sqrt

class TrendService(private val datasetService: DatasetService) {

    /**
     * Detect trend for a given metric using linear regression.
     * Points are sorted by timestamp and regression is computed on (index, value).
     */
    fun detectTrend(metric: String, datasetId: String? = null): TrendResult? {
        var points = if (datasetId != null) {
            val ds = datasetService.getById(datasetId) ?: return null
            ds.points.filter { it.metric == metric }
        } else {
            datasetService.getPointsByMetric(metric)
        }

        if (points.isEmpty()) return null

        points = points.sortedBy { it.timestamp }

        val n = points.size
        if (n < 2) {
            return TrendResult(
                metric = metric,
                direction = "stable",
                slope = 0.0,
                confidence = 0.0,
                periodStart = points.first().timestamp,
                periodEnd = points.last().timestamp
            )
        }

        val result = linearRegression(points.map { it.value })

        val direction = classifyDirection(result.slope, result.rSquared)

        return TrendResult(
            metric = metric,
            direction = direction,
            slope = roundTo(result.slope, 4),
            confidence = roundTo(result.rSquared, 4),
            periodStart = points.first().timestamp,
            periodEnd = points.last().timestamp
        )
    }

    fun detectTrendFromPoints(metric: String, points: List<DataPoint>): TrendResult? {
        val filtered = points.filter { it.metric == metric }.sortedBy { it.timestamp }
        if (filtered.isEmpty()) return null
        if (filtered.size < 2) {
            return TrendResult(
                metric = metric,
                direction = "stable",
                slope = 0.0,
                confidence = 0.0,
                periodStart = filtered.first().timestamp,
                periodEnd = filtered.last().timestamp
            )
        }

        val result = linearRegression(filtered.map { it.value })
        val direction = classifyDirection(result.slope, result.rSquared)

        return TrendResult(
            metric = metric,
            direction = direction,
            slope = roundTo(result.slope, 4),
            confidence = roundTo(result.rSquared, 4),
            periodStart = filtered.first().timestamp,
            periodEnd = filtered.last().timestamp
        )
    }

    data class RegressionResult(val slope: Double, val intercept: Double, val rSquared: Double)

    fun linearRegression(values: List<Double>): RegressionResult {
        val n = values.size
        if (n < 2) return RegressionResult(0.0, values.firstOrNull() ?: 0.0, 0.0)

        val xs = (0 until n).map { it.toDouble() }
        val meanX = xs.average()
        val meanY = values.average()

        var ssXY = 0.0
        var ssXX = 0.0
        var ssYY = 0.0
        for (i in 0 until n) {
            val dx = xs[i] - meanX
            val dy = values[i] - meanY
            ssXY += dx * dy
            ssXX += dx * dx
            ssYY += dy * dy
        }

        val slope = if (ssXX != 0.0) ssXY / ssXX else 0.0
        val intercept = meanY - slope * meanX
        val rSquared = if (ssYY != 0.0) (ssXY * ssXY) / (ssXX * ssYY) else 0.0

        return RegressionResult(slope, intercept, rSquared.coerceIn(0.0, 1.0))
    }

    fun classifyDirection(slope: Double, rSquared: Double): String {
        val threshold = 0.01
        return when {
            abs(slope) < threshold -> "stable"
            slope > 0 -> "up"
            else -> "down"
        }
    }

    private fun roundTo(value: Double, decimals: Int): Double {
        var multiplier = 1.0
        repeat(decimals) { multiplier *= 10 }
        return kotlin.math.round(value * multiplier) / multiplier
    }
}
