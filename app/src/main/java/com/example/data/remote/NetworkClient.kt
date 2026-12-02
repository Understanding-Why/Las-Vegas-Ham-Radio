package com.example.data.remote

import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

object NetworkClient {
  val okHttp: OkHttpClient by lazy {
    OkHttpClient.Builder()
      .connectTimeout(12, TimeUnit.SECONDS)
      .readTimeout(15, TimeUnit.SECONDS)
      .writeTimeout(12, TimeUnit.SECONDS)
      .followRedirects(true)
      .build()
  }

  suspend fun getText(url: String, accept: String = "application/json,text/html,*/*"): Result<String> =
    withContext(Dispatchers.IO) {
      runCatching {
        val request =
          Request.Builder()
            .url(url)
            .header("User-Agent", "VegasHamRadio-Android/1.0 (+https://lasvegashamradio.com)")
            .header("Accept", accept)
            .build()
        okHttp.newCall(request).execute().use { response ->
          if (!response.isSuccessful) {
            error("HTTP ${response.code} ${response.message}")
          }
          response.body?.string() ?: error("Empty response body")
        }
      }
    }
}
