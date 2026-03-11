package com.insightflow

import com.insightflow.models.*
import com.insightflow.services.DatasetService
import com.insightflow.services.TrendService
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TrendServiceTest {

    private lateinit var datasetService: DatasetService
    private lateinit var trendService: TrendService

    @BeforeEach
    fun setup() {
        datasetService = DatasetService()
        trendService = TrendService(datasetService)
    }

    @Test
    fun `detectTrend identifies upward trend`() {
        val ds = datasetService.create(CreateDatasetRequest("Growth"))
        datasetService.addPoints(ds.id, AddPointsRequest(listOf(
            DataPointInput("revenue", 100.0, 1000L),
            DataPointInput("revenue", 200.0, 2000L),
            DataPointInput("revenue", 300.0, 3000L),
            DataPointInput("revenue", 400.0, 4000L),
            DataPointInput("revenue", 500.0, 5000L)
        )))
        val trend = trendService.detectTrend("revenue")
        assertNotNull(trend)
        assertEquals("up", trend.direction)
        assertTrue(trend.slope > 0)
    }

    @Test
    fun `detectTrend identifies downward trend`() {
        val ds = datasetService.create(CreateDatasetRequest("Decline"))
        datasetService.addPoints(ds.id, AddPointsRequest(listOf(
            DataPointInput("users", 500.0, 1000L),
            DataPointInput("users", 400.0, 2000L),
            DataPointInput("users", 300.0, 3000L),
            DataPointInput("users", 200.0, 4000L),
            DataPointInput("users", 100.0, 5000L)
        )))
        val trend = trendService.detectTrend("users")
        assertNotNull(trend)
        assertEquals("down", trend.direction)
        assertTrue(trend.slope < 0)
    }

    @Test
    fun `detectTrend identifies stable trend`() {
        val ds = datasetService.create(CreateDatasetRequest("Stable"))
        datasetService.addPoints(ds.id, AddPointsRequest(listOf(
            DataPointInput("temp", 50.0, 1000L),
            DataPointInput("temp", 50.001, 2000L),
            DataPointInput("temp", 50.0, 3000L),
            DataPointInput("temp", 49.999, 4000L),
            DataPointInput("temp", 50.0, 5000L)
        )))
        val trend = trendService.detectTrend("temp")
        assertNotNull(trend)
        assertEquals("stable", trend.direction)
    }

    @Test
    fun `detectTrend returns null for no data`() {
        assertNull(trendService.detectTrend("nonexistent"))
    }

    @Test
    fun `detectTrend with single point returns stable`() {
        val ds = datasetService.create(CreateDatasetRequest("Single"))
        datasetService.addPoints(ds.id, AddPointsRequest(listOf(
            DataPointInput("single", 42.0, 1000L)
        )))
        val trend = trendService.detectTrend("single")
        assertNotNull(trend)
        assertEquals("stable", trend.direction)
        assertEquals(0.0, trend.slope)
    }

    @Test
    fun `detectTrend with dataset filter`() {
        val ds1 = datasetService.create(CreateDatasetRequest("Up"))
        val ds2 = datasetService.create(CreateDatasetRequest("Down"))
        datasetService.addPoints(ds1.id, AddPointsRequest(listOf(
            DataPointInput("value", 10.0, 1000L),
            DataPointInput("value", 20.0, 2000L),
            DataPointInput("value", 30.0, 3000L)
        )))
        datasetService.addPoints(ds2.id, AddPointsRequest(listOf(
            DataPointInput("value", 30.0, 1000L),
            DataPointInput("value", 20.0, 2000L),
            DataPointInput("value", 10.0, 3000L)
        )))

        val trendUp = trendService.detectTrend("value", ds1.id)
        assertNotNull(trendUp)
        assertEquals("up", trendUp.direction)

        val trendDown = trendService.detectTrend("value", ds2.id)
        assertNotNull(trendDown)
        assertEquals("down", trendDown.direction)
    }

    @Test
    fun `detectTrend returns null for nonexistent dataset`() {
        assertNull(trendService.detectTrend("value", "nonexistent"))
    }

    @Test
    fun `detectTrend confidence is between 0 and 1`() {
        val ds = datasetService.create(CreateDatasetRequest("Conf"))
        datasetService.addPoints(ds.id, AddPointsRequest(listOf(
            DataPointInput("metric", 10.0, 1000L),
            DataPointInput("metric", 20.0, 2000L),
            DataPointInput("metric", 30.0, 3000L)
        )))
        val trend = trendService.detectTrend("metric")
        assertNotNull(trend)
        assertTrue(trend.confidence in 0.0..1.0)
    }

    @Test
    fun `detectTrend period matches data range`() {
        val ds = datasetService.create(CreateDatasetRequest("Period"))
        datasetService.addPoints(ds.id, AddPointsRequest(listOf(
            DataPointInput("x", 1.0, 5000L),
            DataPointInput("x", 2.0, 10000L),
            DataPointInput("x", 3.0, 15000L)
        )))
        val trend = trendService.detectTrend("x")
        assertNotNull(trend)
        assertEquals(5000L, trend.periodStart)
        assertEquals(15000L, trend.periodEnd)
    }

    @Test
    fun `linearRegression computes correct slope for perfect line`() {
        val result = trendService.linearRegression(listOf(0.0, 1.0, 2.0, 3.0, 4.0))
        assertEquals(1.0, result.slope, 0.001)
        assertEquals(1.0, result.rSquared, 0.001)
    }

    @Test
    fun `linearRegression handles constant values`() {
        val result = trendService.linearRegression(listOf(5.0, 5.0, 5.0, 5.0))
        assertEquals(0.0, result.slope, 0.001)
    }

    @Test
    fun `linearRegression handles two points`() {
        val result = trendService.linearRegression(listOf(10.0, 20.0))
        assertEquals(10.0, result.slope, 0.001)
    }

    @Test
    fun `classifyDirection returns up for positive slope`() {
        assertEquals("up", trendService.classifyDirection(0.5, 0.8))
    }

    @Test
    fun `classifyDirection returns down for negative slope`() {
        assertEquals("down", trendService.classifyDirection(-0.5, 0.8))
    }

    @Test
    fun `classifyDirection returns stable for near-zero slope`() {
        assertEquals("stable", trendService.classifyDirection(0.005, 0.8))
        assertEquals("stable", trendService.classifyDirection(-0.005, 0.8))
    }

    @Test
    fun `detectTrendFromPoints works with provided points`() {
        val points = listOf(
            DataPoint("1", "ds", "revenue", 100.0, 1000L),
            DataPoint("2", "ds", "revenue", 200.0, 2000L),
            DataPoint("3", "ds", "revenue", 300.0, 3000L)
        )
        val trend = trendService.detectTrendFromPoints("revenue", points)
        assertNotNull(trend)
        assertEquals("up", trend.direction)
    }

    @Test
    fun `detectTrendFromPoints returns null for empty list`() {
        assertNull(trendService.detectTrendFromPoints("x", emptyList()))
    }
}
