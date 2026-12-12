package com.radi0dud3.core.network

class HttpError(val code: Int, message: String? = null) : Exception(message ?: "HTTP $code")

class TimeoutError(message: String = "timeout") : Exception(message)

object HttpConstants {
    const val UA = "Radi0Dud3/1.0"
    const val FETCH_UA = "Mozilla/5.0 (Radi0Dud3/1.0) AppleWebKit/537.36 Chrome/120.0.0.0"
}
