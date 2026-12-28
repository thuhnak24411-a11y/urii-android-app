package com.urii.app.core.common

sealed interface ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>
    data class Error(
        val message: String,
        val code: String? = null,
        val httpStatus: Int? = null,
        val cause: Throwable? = null
    ) : ApiResult<Nothing>
}
