/*
 * Copyright 2025 Signal Messenger, LLC
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.thoughtcrime.securesms.net

import okhttp3.Interceptor
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.signal.core.util.logging.Log

/**
 * Debug interceptor that logs all REST calls to Signal servers.
 * Useful for debugging and understanding network request flow.
 */
class DebugRestCallInterceptor : Interceptor {

  companion object {
    private val TAG = Log.tag(DebugRestCallInterceptor::class)
  }

  override fun intercept(chain: Interceptor.Chain): Response {
    val request = chain.request()
    val url = request.url
    val method = request.method
    val headers = request.headers
    val requestBody = request.body

    // Log request details
    Log.d(TAG, "========== REST CALL START ==========")
    Log.d(TAG, "URL: $url")
    Log.d(TAG, "Method: $method")
    Log.d(TAG, "Host: ${url.host}")
    Log.d(TAG, "Path: ${url.encodedPath}")
    Log.d(TAG, "Query: ${url.encodedQuery ?: "(none)"}")

    // Log headers
    Log.d(TAG, "Headers:")
    headers.forEach { (name, value) ->
      Log.d(TAG, "  $name: $value")
    }

    // Log request body
    if (requestBody != null) {
      Log.d(TAG, "Request Body:")
      Log.d(TAG, "  Content-Type: ${requestBody.contentType()}")
      Log.d(TAG, "  Content-Length: ${requestBody.contentLength()} bytes")

      // Read and log the full body
      val buffer = Buffer()
      requestBody.writeTo(buffer)
      val bodyString = buffer.readUtf8()
      Log.d(TAG, "  Body Content:")
      Log.d(TAG, bodyString)
    } else {
      Log.d(TAG, "Request Body: (none)")
    }

    // Execute the request
    val startTime = System.currentTimeMillis()
    val response = try {
      chain.proceed(request)
    } catch (e: Exception) {
      Log.e(TAG, "Request failed with exception", e)
      throw e
    }
    val elapsedTime = System.currentTimeMillis() - startTime

    // Log response details
    Log.d(TAG, "Response:")
    Log.d(TAG, "  Status: ${response.code} ${response.message}")
    Log.d(TAG, "  Time: ${elapsedTime}ms")

    val responseBody = response.body
    if (responseBody != null) {
      Log.d(TAG, "  Content-Type: ${responseBody.contentType()}")
      Log.d(TAG, "  Content-Length: ${responseBody.contentLength()} bytes")

      // Read and log the full response body
      val source = responseBody.source()
      source.request(Long.MAX_VALUE) // Buffer the entire body
      val buffer = source.buffer
      val bodyString = buffer.clone().readUtf8()
      Log.d(TAG, "  Body Content:")
      Log.d(TAG, bodyString)
    }

    // Log response headers
    Log.d(TAG, "  Response Headers:")
    response.headers.forEach { (name, value) ->
      Log.d(TAG, "    $name: $value")
    }

    Log.d(TAG, "========== REST CALL END ==========")

    return response
  }
}
