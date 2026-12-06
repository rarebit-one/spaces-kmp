package one.rarebit.spaces.core.net

import com.sun.net.httpserver.HttpServer
import java.io.ByteArrayOutputStream
import java.net.InetSocketAddress
import java.util.zip.GZIPOutputStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class JdkHttpTransportTest {
    @Test
    fun requestsAndDecodesGzipJson() {
        val body = """{"title":"Café"}"""
        val compressed = ByteArrayOutputStream().also { out ->
            GZIPOutputStream(out).use { it.write(body.toByteArray(Charsets.UTF_8)) }
        }.toByteArray()
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/works") { exchange ->
            assertEquals("gzip", exchange.requestHeaders.getFirst("Accept-Encoding"))
            exchange.responseHeaders.add("Content-Encoding", "gzip")
            exchange.sendResponseHeaders(200, compressed.size.toLong())
            exchange.responseBody.use { it.write(compressed) }
        }
        server.start()
        try {
            val response = JdkHttpTransport().get("http://127.0.0.1:${server.address.port}/works", emptyMap())
            assertEquals(200, response.status)
            assertEquals(body, response.body)
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun keepsTheLastRetryAfterPerThread() {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/busy") { exchange ->
            exchange.responseHeaders.add("Retry-After", "7")
            exchange.sendResponseHeaders(429, -1)
            exchange.close()
        }
        server.createContext("/ok") { exchange ->
            exchange.sendResponseHeaders(204, -1)
            exchange.close()
        }
        server.start()
        try {
            val base = "http://127.0.0.1:${server.address.port}"
            val transport = JdkHttpTransport()
            assertEquals(429, transport.post("$base/busy", "{}", null, emptyMap()).status)
            assertEquals("7", transport.retryAfter())
            // A later response without the header clears it: a stale wait is never reused.
            assertEquals(204, transport.get("$base/ok", emptyMap()).status)
            assertNull(transport.retryAfter())
        } finally {
            server.stop(0)
        }
    }
}
