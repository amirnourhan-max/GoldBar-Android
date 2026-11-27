package com.amirnourhan.zarpulse.data

import android.util.Base64
import java.net.HttpURLConnection
import java.net.URL

class GenericSourceFetcher {
    fun fetch(source: SourceConfig): Long {
        require(source.url.startsWith("http://") || source.url.startsWith("https://")) { "لینک نامعتبر است" }
        require(source.regex.isNotBlank()) { "Regex استخراج قیمت خالی است" }

        val connection = (URL(source.url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 12_000
            readTimeout = 12_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "Mozilla/5.0 (Android) ZarPulse/1.1")
            setRequestProperty("Accept-Language", "fa,en;q=0.8")
            if (source.useLogin && source.username.isNotBlank()) {
                val token = Base64.encodeToString(
                    (source.username + ":" + source.password).toByteArray(Charsets.UTF_8),
                    Base64.NO_WRAP
                )
                setRequestProperty("Authorization", "Basic " + token)
            }
            if (source.apiKey.isNotBlank()) {
                setRequestProperty(source.apiHeader.ifBlank { "x-api-key" }, source.apiKey)
            }
            if (source.useSmsOtp && source.otpCode.isNotBlank()) {
                setRequestProperty(source.otpHeader.ifBlank { "X-OTP-Code" }, source.otpCode)
            }
        }

        try {
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (code !in 200..299) error("HTTP " + code)

            val match = Regex(source.regex, setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)).find(body)
                ?: error("قیمت با Regex پیدا نشد")
            val token = if (match.groupValues.size > 1) match.groupValues[1] else match.value
            val normalized = normalizeDigits(token)
                .replace(",", "")
                .replace("٬", "")
                .replace(" ", "")
                .replace("\u00A0", "")
            val numeric = normalized.filter { it.isDigit() || it == '.' }
            val value = numeric.toDoubleOrNull() ?: error("عدد قیمت قابل تبدیل نیست")
            return (value * source.multiplier).toLong()
        } finally {
            connection.disconnect()
        }
    }

    private fun normalizeDigits(text: String): String = buildString(text.length) {
        text.forEach { ch ->
            append(
                when (ch) {
                    '۰', '٠' -> '0'
                    '۱', '١' -> '1'
                    '۲', '٢' -> '2'
                    '۳', '٣' -> '3'
                    '۴', '٤' -> '4'
                    '۵', '٥' -> '5'
                    '۶', '٦' -> '6'
                    '۷', '٧' -> '7'
                    '۸', '٨' -> '8'
                    '۹', '٩' -> '9'
                    else -> ch
                }
            )
        }
    }
}
