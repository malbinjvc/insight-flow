package com.insightflow

import com.insightflow.models.*
import com.insightflow.services.DatasetService
import com.insightflow.services.ReportService
import com.insightflow.services.TrendService
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ReportServiceTest {

    private lateinit var datasetService: DatasetService
    private lateinit var trendService: TrendService
    private lateinit var reportService: ReportService

    @BeforeEach
    fun setup() {
        datasetService = DatasetService()
        trendService = TrendService(datasetService)
        reportService = ReportService(datasetService, trendService)
    }

    private fun createPopulatedDataset(): Dataset {
        val ds = datasetService.create(CreateDatasetRequest("TestData", "Test dataset"))
        datasetService.addPoints(ds.id, AddPointsRequest(listOf(
            DataPointInput("cpu", 40.0, 1000L),
            DataPointInput("cpu", 60.0, 2000L),
            DataPointInput("cpu", 80.0, 3000L),
            DataPointInput("memory", 50.0, 1000L),
            DataPointInput("memory", 55.0, 2000L),
            DataPointInput("memory", 52.0, 3000L)
        )))
        return ds
    }

    @Test
    fun `generateReport creates report with summaries`() {
        val ds = createPopulatedDataset()
        val report = reportService.generateReport(ReportRequest("Test Report", listOf(ds.id)))
        assertNotNull(report)
        assertEquals("Test Report", report.title)
        assertTrue(report.summaries.isNotEmpty())
    }

    @Test
    fun `generateReport creates report with trends`() {
        val ds = createPopulatedDataset()
        val report = reportService.generateReport(ReportRequest("Trend Report", listOf(ds.id)))
        assertNotNull(report)
        assertTrue(report.trends.isNotEmpty())
    }

    @Test
    fun `generateReport returns null for no valid datasets`() {
        val report = reportService.generateReport(ReportRequest("Empty", listOf("nonexistent")))
        assertNull(report)
    }

    @Test
    fun `generateReport includes all dataset ids`() {
        val ds1 = createPopulatedDataset()
        val ds2 = datasetService.create(CreateDatasetRequest("Extra"))
        datasetService.addPoints(ds2.id, AddPointsRequest(listOf(
            DataPointInput("disk", 70.0, 1000L)
        )))
        val report = reportService.generateReport(ReportRequest("Multi", listOf(ds1.id, ds2.id)))
        assertNotNull(report)
        assertEquals(2, report.datasets.size)
    }

    @Test
    fun `getAll returns all reports`() {
        val ds = createPopulatedDataset()
        reportService.generateReport(ReportRequest("R1", listOf(ds.id)))
        reportService.generateReport(ReportRequest("R2", listOf(ds.id)))
        assertEquals(2, reportService.getAll().size)
    }

    @Test
    fun `getAll returns empty list initially`() {
        assertTrue(reportService.getAll().isEmpty())
    }

    @Test
    fun `getById returns existing report`() {
        val ds = createPopulatedDataset()
        val report = reportService.generateReport(ReportRequest("Find Me", listOf(ds.id)))!!
        val found = reportService.getById(report.id)
        assertNotNull(found)
        assertEquals(report.id, found.id)
        assertEquals("Find Me", found.title)
    }

    @Test
    fun `getById returns null for nonexistent report`() {
        assertNull(reportService.getById("nonexistent"))
    }

    @Test
    fun `count returns number of reports`() {
        assertEquals(0, reportService.count())
        val ds = createPopulatedDataset()
        reportService.generateReport(ReportRequest("R1", listOf(ds.id)))
        assertEquals(1, reportService.count())
    }

    @Test
    fun `clear removes all reports`() {
        val ds = createPopulatedDataset()
        reportService.generateReport(ReportRequest("R1", listOf(ds.id)))
        reportService.clear()
        assertEquals(0, reportService.count())
    }

    @Test
    fun `computeSummary calculates correct statistics`() {
        val points = listOf(
            DataPoint("1", "ds", "cpu", 10.0, 1000L),
            DataPoint("2", "ds", "cpu", 20.0, 2000L),
            DataPoint("3", "ds", "cpu", 30.0, 3000L),
            DataPoint("4", "ds", "cpu", 40.0, 4000L),
            DataPoint("5", "ds", "cpu", 50.0, 5000L)
        )
        val summary = reportService.computeSummary("cpu", points)
        assertEquals("cpu", summary.metric)
        assertEquals(5, summary.count)
        assertEquals(10.0, summary.min)
        assertEquals(50.0, summary.max)
        assertEquals(30.0, summary.mean)
        assertEquals(30.0, summary.median)
    }

    @Test
    fun `computeSummary handles empty points`() {
        val summary = reportService.computeSummary("empty", emptyList())
        assertEquals(0, summary.count)
        assertEquals(0.0, summary.min)
        assertEquals(0.0, summary.max)
        assertEquals(0.0, summary.mean)
    }

    @Test
    fun `computeSummary handles single point`() {
        val points = listOf(DataPoint("1", "ds", "x", 42.0, 1000L))
        val summary = reportService.computeSummary("x", points)
        assertEquals(1, summary.count)
        assertEquals(42.0, summary.min)
        assertEquals(42.0, summary.max)
        assertEquals(42.0, summary.mean)
        assertEquals(42.0, summary.median)
        assertEquals(0.0, summary.stdDev)
    }

    @Test
    fun `computeSummary calculates median for even count`() {
        val points = listOf(
            DataPoint("1", "ds", "x", 10.0, 1000L),
            DataPoint("2", "ds", "x", 20.0, 2000L),
            DataPoint("3", "ds", "x", 30.0, 3000L),
            DataPoint("4", "ds", "x", 40.0, 4000L)
        )
        val summary = reportService.computeSummary("x", points)
        assertEquals(25.0, summary.median)
    }

    @Test
    fun `report has generated timestamp`() {
        val ds = createPopulatedDataset()
        val before = System.currentTimeMillis()
        val report = reportService.generateReport(ReportRequest("Timed", listOf(ds.id)))!!
        val after = System.currentTimeMillis()
        assertTrue(report.generatedAt in before..after)
    }
}
