package uz.promo.selling.data.remote

import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import uz.promo.selling.utils.SharedPref

/** No network: the interceptor records the request and answers instead of a server. */
class PushTokenRegistrationTest {
    private val session = SharedPref.deviceToken
    private val pushToken = SharedPref.fcmToken
    private val sent = mutableListOf<Request>()

    private val registration = PushTokenRegistration(
        Retrofit.Builder().baseUrl("https://example.invalid/api/v1/")
            .addConverterFactory(GsonConverterFactory.create())
            .client(OkHttpClient.Builder().addInterceptor { chain ->
                sent += chain.request()
                Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).message("").code(200)
                    .body("""{"success":true,"message":"","data":null}""".toResponseBody()).build()
            }.build())
            .build().create(ApiInterface::class.java)
    )

    @After
    fun restore() {
        SharedPref.deviceToken = session
        SharedPref.fcmToken = pushToken
    }

    private fun sync(session: String, pushToken: String) = runBlocking {
        SharedPref.deviceToken = session
        SharedPref.fcmToken = pushToken
        registration.sync()
    }

    private fun Request.text() = Buffer().also { body!!.writeTo(it) }.readUtf8()

    @Test
    fun loggedInPhoneIsTiedToTheAccount() {
        sync(session = "Bearer me", pushToken = "phone")
        val request = sent.single()
        assertEquals("/api/v1/user/fcm-token", request.url.encodedPath)
        assertEquals("Bearer me", request.header("Authorization"))
        assertEquals("""{"fcmToken":"phone"}""", request.text())
    }

    @Test
    fun loggedOutPhoneIsReleased() {
        sync(session = "", pushToken = "phone")
        val request = sent.single()
        assertEquals("/api/v1/user/fcm-token/detach", request.url.encodedPath)
        assertNull(request.header("Authorization"))
        assertEquals("""{"fcmToken":"phone"}""", request.text())
    }

    @Test
    fun nothingIsSentBeforeFirebaseIssuesAToken() {
        sync(session = "Bearer me", pushToken = "")
        assertTrue(sent.isEmpty())
    }
}
