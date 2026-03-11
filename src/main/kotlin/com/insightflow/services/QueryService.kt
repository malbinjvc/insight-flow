package com.insightflow.services

import com.insightflow.models.*

class QueryService(private val datasetService: DatasetService) {

    /**
     * Parse a natural language query into filters.
     * Supports patterns like:
     * - "show me <metric>" -> metric filter
     * - "where <label> is <value>" -> label filter
     * - "in dataset <name>" -> dataset filter
     * - "above <value>" / "below <value>" / "greater than <value>" / "less than <value>" -> value filter
     * - "from <timestamp> to <timestamp>" -> time range
     */
    fun parseQuery(query: String): Map<String, String> {
        val filters = mutableMapOf<String, String>()
        val lower = query.lowercase()

        // Extract metric: "show me <metric>", "find <metric>", "get <metric>"
        val metricPatterns = listOf("show me ", "show ", "find ", "get ", "query ")
        for (pattern in metricPatterns) {
            if (lower.contains(pattern)) {
                val afterPattern = lower.substringAfter(pattern).trim()
                val metric = afterPattern.split(" ").firstOrNull { it.isNotBlank() }
                if (metric != null && metric !in listOf("where", "in", "above", "below", "from", "data", "all")) {
                    filters["metric"] = metric
                    break
                }
            }
        }

        // Extract dataset filter: "in dataset <name>" or "from dataset <name>"
        val datasetRegex = Regex("(?:in|from) dataset (\\w+)", RegexOption.IGNORE_CASE)
        datasetRegex.find(query)?.let {
            filters["dataset"] = it.groupValues[1]
        }

        // Extract value filters: "above <value>", "greater than <value>"
        val aboveRegex = Regex("(?:above|greater than|more than|over) ([\\d.]+)", RegexOption.IGNORE_CASE)
        aboveRegex.find(query)?.let {
            filters["minValue"] = it.groupValues[1]
        }

        // "below <value>", "less than <value>"
        val belowRegex = Regex("(?:below|less than|under|fewer than) ([\\d.]+)", RegexOption.IGNORE_CASE)
        belowRegex.find(query)?.let {
            filters["maxValue"] = it.groupValues[1]
        }

        // Extract label filter: "where <key> is <value>"
        val labelRegex = Regex("where (\\w+) is (\\w+)", RegexOption.IGNORE_CASE)
        labelRegex.find(query)?.let {
            filters["label.${it.groupValues[1]}"] = it.groupValues[2]
        }

        return filters
    }

    fun executeQuery(query: String): QueryResult {
        val filters = parseQuery(query)
        var points = datasetService.getAllPoints()

        // Apply metric filter
        filters["metric"]?.let { metric ->
            points = points.filter { it.metric.lowercase() == metric.lowercase() }
        }

        // Apply dataset filter
        filters["dataset"]?.let { dsName ->
            val ds = datasetService.getAll().find { it.name.lowercase() == dsName.lowercase() }
            if (ds != null) {
                points = points.filter { it.dataset == ds.id }
            }
        }

        // Apply value filters
        filters["minValue"]?.toDoubleOrNull()?.let { min ->
            points = points.filter { it.value >= min }
        }
        filters["maxValue"]?.toDoubleOrNull()?.let { max ->
            points = points.filter { it.value <= max }
        }

        // Apply label filter
        filters.entries.filter { it.key.startsWith("label.") }.forEach { (key, value) ->
            val labelKey = key.removePrefix("label.")
            points = points.filter { it.labels[labelKey]?.lowercase() == value.lowercase() }
        }

        return QueryResult(
            query = query,
            filters = filters,
            results = points,
            count = points.size
        )
    }

    fun filterPoints(points: List<DataPoint>, filters: Map<String, String>): List<DataPoint> {
        var result = points

        filters["metric"]?.let { metric ->
            result = result.filter { it.metric.lowercase() == metric.lowercase() }
        }
        filters["minValue"]?.toDoubleOrNull()?.let { min ->
            result = result.filter { it.value >= min }
        }
        filters["maxValue"]?.toDoubleOrNull()?.let { max ->
            result = result.filter { it.value <= max }
        }
        filters.entries.filter { it.key.startsWith("label.") }.forEach { (key, value) ->
            val labelKey = key.removePrefix("label.")
            result = result.filter { it.labels[labelKey]?.lowercase() == value.lowercase() }
        }

        return result
    }
}
