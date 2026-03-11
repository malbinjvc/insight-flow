package com.insightflow

import com.insightflow.routes.configureRoutes
import com.insightflow.services.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.application.*
import io.ktor.server.engine.*
import io.ktor.server.netty.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.plugins.statuspages.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.http.*
import kotlinx.serialization.json.Json

fun main() {
    embeddedServer(Netty, port = 8080, module = Application::module).start(wait = true)
}

fun Application.module() {
    install(ContentNegotiation) {
        json(Json {
            prettyPrint = true
            isLenient = true
            ignoreUnknownKeys = true
        })
    }

    install(StatusPages) {
        exception<Throwable> { call, cause ->
            call.respond(
                HttpStatusCode.InternalServerError,
                mapOf("error" to (cause.message ?: "Internal server error"))
            )
        }
    }

    val datasetService = DatasetService()
    val queryService = QueryService(datasetService)
    val trendService = TrendService(datasetService)
    val reportService = ReportService(datasetService, trendService)
    val claudeClient: ClaudeClient = MockClaudeClient()

    routing {
        configureRoutes(datasetService, queryService, trendService, reportService, claudeClient)
    }
}
