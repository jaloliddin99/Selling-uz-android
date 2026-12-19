package uz.promo.selling.data.remote

import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import uz.promo.selling.utils.AuthEvent
import uz.promo.selling.utils.SharedPref
import org.json.JSONObject

class AuthInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val response = chain.proceed(chain.request())

        if (response.code == 401 && !chain.request().url.encodedPath.contains("/auth/")) {
            val refreshToken = SharedPref.refreshToken
            if (refreshToken.isNotBlank()) {
                response.close()

                val json = JSONObject().put("refreshToken", refreshToken).toString()
                val body = json.toRequestBody("application/json".toMediaType())

                val baseUrl = chain.request().url.scheme + "://" +
                        chain.request().url.host +
                        (if (chain.request().url.port != 80 && chain.request().url.port != 443)
                            ":${chain.request().url.port}" else "")

                val refreshRequest = Request.Builder()
                    .url("$baseUrl/api/v1/auth/refresh-token")
                    .post(body)
                    .build()

                val refreshResponse = chain.proceed(refreshRequest)
                if (refreshResponse.isSuccessful) {
                    val responseBody = refreshResponse.body?.string()
                    refreshResponse.close()
                    val jsonResponse = JSONObject(responseBody ?: "")
                    if (jsonResponse.optBoolean("success")) {
                        val data = jsonResponse.optJSONObject("data")
                        val newToken = data?.optString("token")
                        if (!newToken.isNullOrBlank()) {
                            SharedPref.deviceToken = "Bearer $newToken"
                            SharedPref.loginTime = System.currentTimeMillis()

                            val retryRequest = chain.request().newBuilder()
                                .header("Authorization", "Bearer $newToken")
                                .build()
                            return chain.proceed(retryRequest)
                        }
                    }
                } else {
                    val refreshCode = refreshResponse.code
                    refreshResponse.close()
                    // A 5xx here means the server is down/restarting (e.g. 502
                    // during a deploy), NOT that the session is invalid — keep
                    // the tokens and let the caller surface a server error.
                    if (refreshCode >= 500) {
                        return response.withoutBody(refreshCode)
                    }
                }
                // Refresh definitively rejected - session expired, go on as a guest
                AuthEvent.emitUnauthorized()
                return response.withoutBody(401)
            }
            // User not logged in, just return the 401 response without redirecting
            return response
        }
        return response
    }

    /** The original body was closed to make room for the refresh call; reading it again crashes the app. */
    private fun Response.withoutBody(code: Int) = newBuilder().code(code).body("".toResponseBody()).build()
}
