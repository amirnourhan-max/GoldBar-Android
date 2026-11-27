package com.amirnourhan.zarpulse.data

data class SourceConfig(
    val id: String,
    val name: String,
    val asset: String,
    val url: String,
    val regex: String,
    val enabled: Boolean = true,
    val includeInAverage: Boolean = true,
    val weight: Double = 1.0,
    val multiplier: Double = 1.0,
    val useLogin: Boolean = false,
    val username: String = "",
    val password: String = "",
    val apiKey: String = "",
    val apiHeader: String = "x-api-key",
    val useSmsOtp: Boolean = false,
    val otpCode: String = "",
    val otpHeader: String = "X-OTP-Code"
)

data class SourceHealth(
    val ok: Boolean = false,
    val lastValue: Long? = null,
    val latencyMs: Long = 0L,
    val checkedAt: Long = 0L,
    val error: String = ""
)

data class SourceSample(
    val value: Long,
    val source: String,
    val weight: Double = 1.0
)
