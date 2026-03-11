package com.insightflow

import com.insightflow.models.*
import com.insightflow.services.DatasetService
import com.insightflow.services.QueryService
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.assertNotNull

class QueryServiceTest {

    private lateinit var datasetService: DatasetService
    private lateinit var queryService: QueryService

    @BeforeEach
    fun setup() {
        datasetService = DatasetService()
        queryService = QueryService(datasetService)

        // Set up test data
        val ds = datasetService.create(CreateDatasetRequest("servers", "Server metrics"))
        datasetService.addPoints(ds.id, AddPointsRequest(listOf(
            DataPointInput("cpu", 40.0, 1000L, mapOf("region" to "east")),
            DataPointInput("cpu", 85.0, 2000L, mapOf("region" to "west")),
            DataPointInput("memory", 60.0, 1000L, mapOf("region" to "east")),
            DataPointInput("memory", 90.0, 2000L, mapOf("region" to "west")),
            DataPointInput("disk", 30.0, 1000L, mapOf("region" to "east"))
        )))
    }

    @Test
    fun `parseQuery extracts metric from show me`() {
        val filters = queryService.parseQuery("show me cpu")
        assertEquals("cpu", filters["metric"])
    }

    @Test
    fun `parseQuery extracts metric from find`() {
        val filters = queryService.parseQuery("find memory usage")
        assertEquals("memory", filters["metric"])
    }

    @Test
    fun `parseQuery extracts metric from get`() {
        val filters = queryService.parseQuery("get disk stats")
        assertEquals("disk", filters["metric"])
    }

    @Test
    fun `parseQuery extracts above value filter`() {
        val filters = queryService.parseQuery("show me cpu above 50")
        assertEquals("cpu", filters["metric"])
        assertEquals("50", filters["minValue"])
    }

    @Test
    fun `parseQuery extracts below value filter`() {
        val filters = queryService.parseQuery("show me cpu below 80")
        assertEquals("cpu", filters["metric"])
        assertEquals("80", filters["maxValue"])
    }

    @Test
    fun `parseQuery extracts greater than filter`() {
        val filters = queryService.parseQuery("find memory greater than 70")
        assertEquals("memory", filters["metric"])
        assertEquals("70", filters["minValue"])
    }

    @Test
    fun `parseQuery extracts less than filter`() {
        val filters = queryService.parseQuery("find memory less than 80")
        assertEquals("memory", filters["metric"])
        assertEquals("80", filters["maxValue"])
    }

    @Test
    fun `parseQuery extracts label filter`() {
        val filters = queryService.parseQuery("show me cpu where region is east")
        assertEquals("cpu", filters["metric"])
        assertEquals("east", filters["label.region"])
    }

    @Test
    fun `parseQuery handles empty query`() {
        val filters = queryService.parseQuery("")
        assertTrue(filters.isEmpty())
    }

    @Test
    fun `parseQuery handles unknown format`() {
        val filters = queryService.parseQuery("hello world")
        assertTrue(filters.isEmpty())
    }

    @Test
    fun `executeQuery filters by metric`() {
        val result = queryService.executeQuery("show me cpu")
        assertEquals(2, result.count)
        assertTrue(result.results.all { it.metric == "cpu" })
    }

    @Test
    fun `executeQuery filters by value above`() {
        val result = queryService.executeQuery("show me cpu above 50")
        assertEquals(1, result.count)
        assertTrue(result.results.all { it.value >= 50 })
    }

    @Test
    fun `executeQuery filters by value below`() {
        val result = queryService.executeQuery("show me cpu below 50")
        assertEquals(1, result.count)
        assertTrue(result.results.all { it.value <= 50 })
    }

    @Test
    fun `executeQuery filters by label`() {
        val result = queryService.executeQuery("show me cpu where region is east")
        assertEquals(1, result.count)
        assertEquals("east", result.results.first().labels["region"])
    }

    @Test
    fun `executeQuery returns query string in result`() {
        val result = queryService.executeQuery("show me cpu")
        assertEquals("show me cpu", result.query)
    }

    @Test
    fun `executeQuery returns filters in result`() {
        val result = queryService.executeQuery("show me cpu above 50")
        assertNotNull(result.filters["metric"])
        assertNotNull(result.filters["minValue"])
    }

    @Test
    fun `executeQuery returns empty results for no match`() {
        val result = queryService.executeQuery("show me nonexistent")
        assertEquals(0, result.count)
        assertTrue(result.results.isEmpty())
    }

    @Test
    fun `filterPoints applies metric filter`() {
        val points = listOf(
            DataPoint("1", "ds", "cpu", 40.0, 1000L),
            DataPoint("2", "ds", "memory", 60.0, 1000L)
        )
        val filtered = queryService.filterPoints(points, mapOf("metric" to "cpu"))
        assertEquals(1, filtered.size)
        assertEquals("cpu", filtered.first().metric)
    }

    @Test
    fun `filterPoints applies minValue filter`() {
        val points = listOf(
            DataPoint("1", "ds", "cpu", 40.0, 1000L),
            DataPoint("2", "ds", "cpu", 80.0, 2000L)
        )
        val filtered = queryService.filterPoints(points, mapOf("minValue" to "50"))
        assertEquals(1, filtered.size)
        assertEquals(80.0, filtered.first().value)
    }

    @Test
    fun `filterPoints applies maxValue filter`() {
        val points = listOf(
            DataPoint("1", "ds", "cpu", 40.0, 1000L),
            DataPoint("2", "ds", "cpu", 80.0, 2000L)
        )
        val filtered = queryService.filterPoints(points, mapOf("maxValue" to "50"))
        assertEquals(1, filtered.size)
        assertEquals(40.0, filtered.first().value)
    }

    @Test
    fun `filterPoints applies label filter`() {
        val points = listOf(
            DataPoint("1", "ds", "cpu", 40.0, 1000L, mapOf("env" to "prod")),
            DataPoint("2", "ds", "cpu", 80.0, 2000L, mapOf("env" to "dev"))
        )
        val filtered = queryService.filterPoints(points, mapOf("label.env" to "prod"))
        assertEquals(1, filtered.size)
        assertEquals("prod", filtered.first().labels["env"])
    }

    @Test
    fun `filterPoints with empty filters returns all points`() {
        val points = listOf(
            DataPoint("1", "ds", "cpu", 40.0, 1000L),
            DataPoint("2", "ds", "memory", 60.0, 1000L)
        )
        val filtered = queryService.filterPoints(points, emptyMap())
        assertEquals(2, filtered.size)
    }
}
