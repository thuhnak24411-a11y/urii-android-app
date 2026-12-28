package com.urii.app.core.network

import com.urii.app.core.common.ApiResult
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException

object HttpErrorParser {
    private val fallbackMessage = "Đã xảy ra lỗi. Vui lòng thử lại."

    fun parse(error: Throwable, json: Json): ApiResult.Error {
        return when (error) {
            is HttpException -> {
                val rawBody = runCatching { error.response()?.errorBody()?.string() }.getOrNull()
                val obj = rawBody?.let {
                    runCatching { json.parseToJsonElement(it).jsonObject }.getOrNull()
                }
                val serverMessage = obj?.get("message")?.jsonPrimitive?.content?.takeIf { it.isNotBlank() }
                val serverCode = obj?.get("code")?.jsonPrimitive?.content?.takeIf { it.isNotBlank() }
                ApiResult.Error(
                    message = serverMessage ?: defaultMessageForStatus(error.code()),
                    code = serverCode,
                    httpStatus = error.code(),
                    cause = error
                )
            }
            is SocketTimeoutException -> ApiResult.Error(
                message = "Máy chủ phản hồi quá lâu (hết thời gian chờ). Vui lòng thử lại sau.",
                code = "TIMEOUT_ERROR",
                cause = error
            )
            is IOException -> ApiResult.Error(
                message = "Không thể kết nối máy chủ. Vui lòng kiểm tra mạng và địa chỉ Backend.",
                code = "NETWORK_ERROR",
                cause = error
            )
            else -> ApiResult.Error(
                message = error.message?.takeIf { it.isNotBlank() } ?: fallbackMessage,
                cause = error
            )
        }
    }

    private fun defaultMessageForStatus(code: Int): String = when (code) {
        400 -> "Dữ liệu gửi lên không hợp lệ."
        401 -> "Phiên đăng nhập không hợp lệ hoặc đã hết hạn."
        403 -> "Bạn không có quyền thực hiện thao tác này."
        404 -> "Không tìm thấy dữ liệu yêu cầu."
        409 -> "Dữ liệu đã tồn tại."
        429 -> "Thao tác quá nhanh. Vui lòng thử lại sau."
        in 500..599 -> "Lỗi máy chủ. Vui lòng thử lại sau."
        else -> fallbackMessage
    }
}
