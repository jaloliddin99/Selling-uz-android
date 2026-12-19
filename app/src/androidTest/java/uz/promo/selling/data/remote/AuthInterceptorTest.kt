package uz.promo.selling.data.remote

import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okhttp3.logging.HttpLoggingInterceptor
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import uz.promo.selling.utils.SharedPref

/** No network: the last interceptor answers instead of a server. */
class AuthInterceptorTest {
    private val token = SharedPref.deviceToken
    private val refresh = SharedPref.refreshToken

    @After
    fun restoreSession() {
        SharedPref.deviceToken = token
        SharedPref.refreshToken = refresh
    }

    /** The logger reads every reply, as in the app; that is what used to crash on a closed one. */
    private fun replyWhenRefreshAnswers(code: Int): Pair<Int, String> {
        SharedPref.deviceToken = "Bearer expired"
        SharedPref.refreshToken = "expired"
        val client = OkHttpClient.Builder()
            .addInterceptor(HttpLoggingInterceptor().setLevel(HttpLoggingInterceptor.Level.BODY))
            .addInterceptor(AuthInterceptor())
            .addInterceptor { chain ->
                val isRefresh = chain.request().url.encodedPath.endsWith("/auth/refresh-token")
                Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).message("")
                    .code(if (isRefresh) code else 401).body("refused".toResponseBody()).build()
            }
            .build()
        val request = Request.Builder().url("https://example.invalid/api/v1/post").build()
        return client.newCall(request).execute().use { it.code to it.body.string() }
    }

    @Test
    fun expiredSessionEndsInAReadableReply() {
        assertEquals(401 to "", replyWhenRefreshAnswers(401))
    }

    @Test
    fun serverDownDuringRefreshKeepsTheSession() {
        assertEquals(503 to "", replyWhenRefreshAnswers(503))
        assertEquals("expired", SharedPref.refreshToken)
    }
}
