package com.offlinebible.app

import com.offlinebible.app.data.remote.CatalogTranslation
import java.net.InetAddress
import java.net.ServerSocket
import kotlin.concurrent.thread

/** Serves the small BSB sample (Genesis 1, Psalms 1 and 23, John 3) the way bible.helloao.org serves a full translation. */
class TestServer : AutoCloseable {
    private val bytes = javaClass.classLoader!!.getResourceAsStream("bsb_sample.json")!!.readBytes()
    private val server = ServerSocket(0, 50, InetAddress.getByName("127.0.0.1"))

    init {
        thread(isDaemon = true) {
            while (!server.isClosed) {
                val socket = runCatching { server.accept() }.getOrNull() ?: break
                socket.use { s ->
                    val reader = s.getInputStream().bufferedReader()
                    val requestLine = reader.readLine().orEmpty()
                    while (!reader.readLine().isNullOrEmpty()) Unit // skip headers
                    val ok = requestLine.startsWith("GET /api/BSB/complete.json")
                    val body = if (ok) bytes else "not found".toByteArray()
                    val head = "HTTP/1.1 ${if (ok) "200 OK" else "404 Not Found"}\r\n" +
                        "Content-Type: application/json\r\nContent-Length: ${body.size}\r\nConnection: close\r\n\r\n"
                    s.getOutputStream().apply { write(head.toByteArray()); write(body); flush() }
                }
            }
        }
    }

    val translation = CatalogTranslation(
        id = "BSB", name = "Berean Standard Bible", englishName = "Berean Standard Bible", shortName = "BSB",
        language = "eng", languageName = "English", licenseUrl = "https://berean.bible/",
        licenseSummary = "Public domain", numberOfBooks = 3, verseCount = 0,
        completeUrl = "http://127.0.0.1:${server.localPort}/api/BSB/complete.json",
    )

    override fun close() = server.close()
}
