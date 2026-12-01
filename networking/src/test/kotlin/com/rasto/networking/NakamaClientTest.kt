package com.rasto.networking

import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import java.util.Base64

class NakamaClientTest {
    private lateinit var server: MockWebServer
    private lateinit var client: NakamaClient

    @Before fun setUp() {
        server = MockWebServer().apply { start() }
        client = NakamaClient(
            NakamaConfig(host = "unused", port = 7350, useSsl = false, serverKey = "testkey"),
            baseUrlOverride = server.url("/"),
        )
    }

    @After fun tearDown() = server.shutdown()

    private fun jwt(vararg claims: Pair<String, Any>): String {
        val enc = Base64.getUrlEncoder().withoutPadding()
        val body = claims.joinToString(",", "{", "}") { (k, v) ->
            if (v is String && !v.startsWith("{")) "\"$k\":\"$v\"" else "\"$k\":$v"
        }
        return enc.encodeToString("{\"alg\":\"HS256\"}".toByteArray()) + "." +
            enc.encodeToString(body.toByteArray()) + ".sig"
    }

    @Test fun googleAuthUsesBasicAuthAndParsesSession() = runTest {
        val token = jwt("uid" to "u-1", "usn" to "player1", "exp" to 4_000_000_000L)
        server.enqueue(MockResponse().setBody("""{"token":"$token","refresh_token":"r","created":true}"""))

        val result = client.authenticateGoogle("google-id-token")

        val req = server.takeRequest()
        assertEquals("POST", req.method)
        assertEquals("/v2/account/authenticate/google?create=true", req.path)
        val expected = "Basic " + Base64.getEncoder().encodeToString("testkey:".toByteArray())
        assertEquals(expected, req.getHeader("Authorization"))
        assertEquals("""{"token":"google-id-token"}""", req.body.readUtf8())
        assertTrue(result.created)
        assertEquals("u-1", result.session.userId)
        assertEquals("player1", result.session.username)
    }

    @Test fun rpcPayloadIsSentAsJsonString() = runTest {
        server.enqueue(MockResponse().setBody("""{"id":"x","payload":"{\"ok\":true}"}"""))
        val session = NakamaSession(jwt("uid" to "u", "exp" to 4_000_000_000L), "r")

        val payload = client.rpc(session, "rasto_ping", """{"a":1}""")

        val req = server.takeRequest()
        assertEquals("/v2/rpc/rasto_ping", req.path)
        assertTrue(req.getHeader("Authorization")!!.startsWith("Bearer "))
        assertEquals("\"{\\\"a\\\":1}\"", req.body.readUtf8())
        assertEquals("""{"ok":true}""", payload)
    }

    @Test fun conflictErrorIsMapped() = runTest {
        server.enqueue(MockResponse().setResponseCode(409).setBody("""{"code":6,"message":"Username is already in use."}"""))
        val session = NakamaSession(jwt("uid" to "u", "exp" to 4_000_000_000L), "r")
        try {
            client.rpc(session, "rasto_complete_profile", "{}")
            fail("hata bekleniyordu")
        } catch (e: NakamaException) {
            assertEquals(NakamaException.Kind.CONFLICT, e.kind)
        }
    }

    @Test fun jwtWithObjectClaimStillParses() {
        val token = jwt("uid" to "abc", "vrs" to "{\"k\":\"v\"}", "exp" to 10L)
        val s = NakamaSession(token, "")
        assertEquals("abc", s.userId)
        assertTrue(s.isExpired(nowEpochSec = 100))
    }
}
