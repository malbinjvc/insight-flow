package com.insightflow.services

import com.insightflow.models.*
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class DatasetService {
    private val datasets = ConcurrentHashMap<String, Dataset>()

    fun create(request: CreateDatasetRequest): Dataset {
        val id = UUID.randomUUID().toString().take(8)
        val dataset = Dataset(
            id = id,
            name = request.name,
            description = request.description
        )
        datasets[id] = dataset
        return dataset
    }

    fun getAll(): List<Dataset> = datasets.values.toList()

    fun getById(id: String): Dataset? = datasets[id]

    fun delete(id: String): Boolean = datasets.remove(id) != null

    fun addPoints(datasetId: String, request: AddPointsRequest): Dataset? {
        val dataset = datasets[datasetId] ?: return null
        val points = request.points.map { input ->
            DataPoint(
                id = UUID.randomUUID().toString().take(8),
                dataset = datasetId,
                metric = input.metric,
                value = input.value,
                timestamp = input.timestamp,
                labels = input.labels
            )
        }
        dataset.points.addAll(points)
        return dataset
    }

    fun getPointsByMetric(metric: String): List<DataPoint> {
        return datasets.values.flatMap { ds ->
            ds.points.filter { it.metric == metric }
        }
    }

    fun getAllPoints(): List<DataPoint> {
        return datasets.values.flatMap { it.points }
    }

    fun totalPoints(): Int = datasets.values.sumOf { it.points.size }

    fun count(): Int = datasets.size

    fun clear() {
        datasets.clear()
    }
}
