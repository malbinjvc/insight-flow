package com.insightflow.routes

import com.insightflow.models.*
import com.insightflow.services.*
import io.ktor.http.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*

fun Route.configureRoutes(
    datasetService: DatasetService,
    queryService: QueryService,
    trendService: TrendService,
    reportService: ReportService,
    claudeClient: ClaudeClient
) {
    // Health check
    get("/health") {
        call.respond(mapOf("status" to "healthy", "service" to "InsightFlow"))
    }

    route("/api") {
        // Dataset CRUD
        post("/datasets") {
            val request = call.receive<CreateDatasetRequest>()
            val dataset = datasetService.create(request)
            call.respond(HttpStatusCode.Created, dataset)
        }

        get("/datasets") {
            call.respond(datasetService.getAll())
        }

        get("/datasets/{id}") {
            val id = call.parameters["id"] ?: return@get call.respond(
                HttpStatusCode.BadRequest, mapOf("error" to "Missing id")
            )
            val dataset = datasetService.getById(id)
            if (dataset != null) {
                call.respond(dataset)
            } else {
                call.respond(HttpStatusCode.NotFound, mapOf("error" to "Dataset not found"))
            }
        }

        delete("/datasets/{id}") {
            val id = call.parameters["id"] ?: return@delete call.respond(
                HttpStatusCode.BadRequest, mapOf("error" to "Missing id")
            )
            if (datasetService.delete(id)) {
                call.respond(HttpStatusCode.OK, mapOf("message" to "Dataset deleted"))
            } else {
                call.respond(HttpStatusCode.NotFound, mapOf("error" to "Dataset not found"))
            }
        }

        // Add data points to dataset
        post("/datasets/{id}/points") {
            val id = call.parameters["id"] ?: return@post call.respond(
                HttpStatusCode.BadRequest, mapOf("error" to "Missing id")
            )
            val request = call.receive<AddPointsRequest>()
            val dataset = datasetService.addPoints(id, request)
            if (dataset != null) {
                call.respond(HttpStatusCode.Created, dataset)
            } else {
                call.respond(HttpStatusCode.NotFound, mapOf("error" to "Dataset not found"))
            }
        }

        // Natural language query
        post("/query") {
            val request = call.receive<QueryRequest>()
            val result = queryService.executeQuery(request.query)
            call.respond(result)
        }

        // Trend detection
        post("/trends") {
            val request = call.receive<TrendRequest>()
            val trend = trendService.detectTrend(request.metric, request.datasetId)
            if (trend != null) {
                call.respond(trend)
            } else {
                call.respond(
                    HttpStatusCode.NotFound,
                    mapOf("error" to "No data found for metric '${request.metric}'")
                )
            }
        }

        // Report generation
        post("/reports") {
            val request = call.receive<ReportRequest>()
            val report = reportService.generateReport(request)
            if (report != null) {
                call.respond(HttpStatusCode.Created, report)
            } else {
                call.respond(
                    HttpStatusCode.BadRequest,
                    mapOf("error" to "No valid datasets found for the given IDs")
                )
            }
        }

        get("/reports") {
            call.respond(reportService.getAll())
        }

        get("/reports/{id}") {
            val id = call.parameters["id"] ?: return@get call.respond(
                HttpStatusCode.BadRequest, mapOf("error" to "Missing id")
            )
            val report = reportService.getById(id)
            if (report != null) {
                call.respond(report)
            } else {
                call.respond(HttpStatusCode.NotFound, mapOf("error" to "Report not found"))
            }
        }

        // Stats
        get("/stats") {
            val stats = StatsData(
                totalDatasets = datasetService.count(),
                totalPoints = datasetService.totalPoints(),
                totalReports = reportService.count()
            )
            call.respond(stats)
        }
    }
}
