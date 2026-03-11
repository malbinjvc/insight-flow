package com.insightflow

import com.insightflow.models.*
import com.insightflow.services.DatasetService
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DatasetServiceTest {

    private lateinit var service: DatasetService

    @BeforeEach
    fun setup() {
        service = DatasetService()
    }

    @Test
    fun `create dataset returns valid dataset`() {
        val ds = service.create(CreateDatasetRequest("Sales", "Monthly sales data"))
        assertNotNull(ds.id)
        assertEquals("Sales", ds.name)
        assertEquals("Monthly sales data", ds.description)
        assertTrue(ds.points.isEmpty())
    }

    @Test
    fun `create dataset with empty description`() {
        val ds = service.create(CreateDatasetRequest("Logs"))
        assertEquals("Logs", ds.name)
        assertEquals("", ds.description)
    }

    @Test
    fun `getAll returns all datasets`() {
        service.create(CreateDatasetRequest("A"))
        service.create(CreateDatasetRequest("B"))
        service.create(CreateDatasetRequest("C"))
        assertEquals(3, service.getAll().size)
    }

    @Test
    fun `getAll returns empty list when no datasets`() {
        assertTrue(service.getAll().isEmpty())
    }

    @Test
    fun `getById returns existing dataset`() {
        val ds = service.create(CreateDatasetRequest("Test"))
        val found = service.getById(ds.id)
        assertNotNull(found)
        assertEquals(ds.id, found.id)
    }

    @Test
    fun `getById returns null for nonexistent id`() {
        assertNull(service.getById("nonexistent"))
    }

    @Test
    fun `delete removes dataset and returns true`() {
        val ds = service.create(CreateDatasetRequest("ToDelete"))
        assertTrue(service.delete(ds.id))
        assertNull(service.getById(ds.id))
    }

    @Test
    fun `delete returns false for nonexistent id`() {
        assertTrue(!service.delete("nonexistent"))
    }

    @Test
    fun `addPoints adds data points to dataset`() {
        val ds = service.create(CreateDatasetRequest("Metrics"))
        val request = AddPointsRequest(listOf(
            DataPointInput("cpu", 45.0, 1000L),
            DataPointInput("cpu", 55.0, 2000L)
        ))
        val updated = service.addPoints(ds.id, request)
        assertNotNull(updated)
        assertEquals(2, updated.points.size)
    }

    @Test
    fun `addPoints returns null for nonexistent dataset`() {
        val request = AddPointsRequest(listOf(DataPointInput("cpu", 45.0)))
        assertNull(service.addPoints("nonexistent", request))
    }

    @Test
    fun `addPoints preserves existing points`() {
        val ds = service.create(CreateDatasetRequest("Metrics"))
        service.addPoints(ds.id, AddPointsRequest(listOf(DataPointInput("cpu", 45.0))))
        service.addPoints(ds.id, AddPointsRequest(listOf(DataPointInput("mem", 70.0))))
        val result = service.getById(ds.id)!!
        assertEquals(2, result.points.size)
    }

    @Test
    fun `getPointsByMetric returns matching points across datasets`() {
        val ds1 = service.create(CreateDatasetRequest("Server1"))
        val ds2 = service.create(CreateDatasetRequest("Server2"))
        service.addPoints(ds1.id, AddPointsRequest(listOf(
            DataPointInput("cpu", 40.0),
            DataPointInput("memory", 60.0)
        )))
        service.addPoints(ds2.id, AddPointsRequest(listOf(
            DataPointInput("cpu", 80.0)
        )))
        val cpuPoints = service.getPointsByMetric("cpu")
        assertEquals(2, cpuPoints.size)
    }

    @Test
    fun `getPointsByMetric returns empty for unknown metric`() {
        val ds = service.create(CreateDatasetRequest("Test"))
        service.addPoints(ds.id, AddPointsRequest(listOf(DataPointInput("cpu", 40.0))))
        assertTrue(service.getPointsByMetric("disk").isEmpty())
    }

    @Test
    fun `totalPoints counts all points across datasets`() {
        val ds1 = service.create(CreateDatasetRequest("A"))
        val ds2 = service.create(CreateDatasetRequest("B"))
        service.addPoints(ds1.id, AddPointsRequest(listOf(
            DataPointInput("x", 1.0),
            DataPointInput("y", 2.0)
        )))
        service.addPoints(ds2.id, AddPointsRequest(listOf(
            DataPointInput("z", 3.0)
        )))
        assertEquals(3, service.totalPoints())
    }

    @Test
    fun `count returns number of datasets`() {
        assertEquals(0, service.count())
        service.create(CreateDatasetRequest("A"))
        assertEquals(1, service.count())
        service.create(CreateDatasetRequest("B"))
        assertEquals(2, service.count())
    }

    @Test
    fun `clear removes all datasets`() {
        service.create(CreateDatasetRequest("A"))
        service.create(CreateDatasetRequest("B"))
        service.clear()
        assertEquals(0, service.count())
        assertTrue(service.getAll().isEmpty())
    }

    @Test
    fun `addPoints with labels preserves label data`() {
        val ds = service.create(CreateDatasetRequest("Labeled"))
        service.addPoints(ds.id, AddPointsRequest(listOf(
            DataPointInput("cpu", 45.0, labels = mapOf("region" to "us-east", "env" to "prod"))
        )))
        val point = service.getById(ds.id)!!.points.first()
        assertEquals("us-east", point.labels["region"])
        assertEquals("prod", point.labels["env"])
    }

    @Test
    fun `getAllPoints returns all data points`() {
        val ds1 = service.create(CreateDatasetRequest("A"))
        val ds2 = service.create(CreateDatasetRequest("B"))
        service.addPoints(ds1.id, AddPointsRequest(listOf(DataPointInput("x", 1.0))))
        service.addPoints(ds2.id, AddPointsRequest(listOf(DataPointInput("y", 2.0))))
        assertEquals(2, service.getAllPoints().size)
    }
}
