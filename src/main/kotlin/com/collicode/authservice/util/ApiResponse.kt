package com.collicode.authservice.util

data class ApiResponse(
    val success: Boolean,
    val message: String,
    val data: Any? = null,
    val timestamp: Long = System.currentTimeMillis()
) {
    companion object {
        fun success(message: String, data: Any? = null): ApiResponse {
            return ApiResponse(true, message, data)
        }

        fun error(message: String): ApiResponse {
            return ApiResponse(false, message)
        }
    }
}