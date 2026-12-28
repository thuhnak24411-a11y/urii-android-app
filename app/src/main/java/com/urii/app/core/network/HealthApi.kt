package com.urii.app.core.network

import retrofit2.http.GET
import retrofit2.http.Query

@kotlinx.serialization.Serializable
data class HealthResponse(
    val status: String = "",
    val message: String = ""
)

interface HealthApi {
    @GET("/")
    suspend fun checkHealth(@Query("health") health: Boolean = true): HealthResponse
}
