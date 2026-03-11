package com.insightflow

import com.insightflow.models.*
import com.insightflow.services.MockClaudeClient
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.assertContains

class ClaudeClientTest {

    private lateinit var client: MockClaudeClient

    @BeforeEach
    fun setup() {
        client = MockClaudeClient()
    }

    @Test
    fun `analyze returns trend response for trend prompt`() {
        val result = client.analyze("What is the trend?")
        assertTrue(result.contains("trend", ignoreCase = true))
    }

    @Test
    fun `analyze returns anomaly response for anomaly prompt`() {
        val result = client.analyze("Are there anomalies?")
        assertTrue(result.contains("anomal", ignoreCase = true))
    }

    @Test
    fun `analyze returns summary response for summary prompt`() {
        val result = client.analyze("Give me a summary")
        assertTrue(result.contains("distribution", ignoreCase = true))
    }

    @Test
    fun `analyze returns prediction response for predict prompt`() {
        val result = client.analyze("Can you predict the future?")
        assertTrue(result.contains("trajectory", ignoreCase = true))
    }

    @Test
    fun `analyze returns generic response for unknown prompt`() {
        val result = client.analyze("hello world")
        assertTrue(result.contains("Analysis"))
    }

    @Test
    fun `getCallCount increments on each call`() {
        assertEquals(0, client.getCallCount())
        client.analyze("test")
        assertEquals(1, client.getCallCount())
        client.analyze("test2")
        assertEquals(2, client.getCallCount())
    }

    @Test
    fun `summarizeData handles empty points`() {
        val result = client.summarizeData(emptyList())
        assertEquals("No data points to summarize.", result)
    }

    @Test
    fun `summarizeData returns summary for data points`() {
        val points = listOf(
            DataPoint("1", "ds", "cpu", 40.0, 1000L),
            DataPoint("2", "ds", "cpu", 60.0, 2000L)
        )
        val result = client.summarizeData(points)
        assertTrue(result.contains("2 data points"))
        assertTrue(result.contains("cpu"))
    }

    @Test
    fun `summarizeData reports multiple metrics`() {
        val points = listOf(
            DataPoint("1", "ds", "cpu", 40.0, 1000L),
            DataPoint("2", "ds", "memory", 60.0, 2000L)
        )
        val result = client.summarizeData(points)
        assertTrue(result.contains("2 metric(s)"))
    }

    @Test
    fun `explainTrend returns upward explanation`() {
        val trend = TrendResult("revenue", "up", 10.5, 0.95, 1000L, 5000L)
        val result = client.explainTrend(trend)
        assertTrue(result.contains("upward"))
        assertTrue(result.contains("revenue"))
        assertTrue(result.contains("95%"))
    }

    @Test
    fun `explainTrend returns downward explanation`() {
        val trend = TrendResult("users", "down", -5.0, 0.80, 1000L, 5000L)
        val result = client.explainTrend(trend)
        assertTrue(result.contains("downward"))
        assertTrue(result.contains("decline"))
    }

    @Test
    fun `explainTrend returns stable explanation`() {
        val trend = TrendResult("temp", "stable", 0.001, 0.1, 1000L, 5000L)
        val result = client.explainTrend(trend)
        assertTrue(result.contains("stable"))
    }

    @Test
    fun `getCallLog tracks all calls`() {
        client.analyze("test prompt")
        client.summarizeData(emptyList())
        client.explainTrend(TrendResult("x", "up", 1.0, 0.9, 0, 1))
        val log = client.getCallLog()
        assertEquals(3, log.size)
        assertTrue(log[0].startsWith("analyze:"))
        assertTrue(log[1].startsWith("summarizeData:"))
        assertTrue(log[2].startsWith("explainTrend:"))
    }

    @Test
    fun `reset clears call count and log`() {
        client.analyze("test")
        client.analyze("test2")
        assertEquals(2, client.getCallCount())
        client.reset()
        assertEquals(0, client.getCallCount())
        assertTrue(client.getCallLog().isEmpty())
    }

    @Test
    fun `all methods increment call count`() {
        client.analyze("a")
        client.summarizeData(emptyList())
        client.explainTrend(TrendResult("x", "up", 1.0, 0.9, 0, 1))
        assertEquals(3, client.getCallCount())
    }
}
