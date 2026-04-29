package server

import controller.Router
import java.net.ServerSocket
import java.util.concurrent.Executors

class HttpServer(private val port: Int = 8080, private val poolSize: Int = 10) {
    private val router = Router()
    private val parser = HttpParser()
    private val threadPool = Executors.newFixedThreadPool(poolSize)
    private var running = false

    fun start() {
        running = true
        val serverSocket = ServerSocket(port)
        println("Server started on port $port")

        while (running) {
            try {
                val clientSocket = serverSocket.accept()
                threadPool.submit {
                    handleClient(clientSocket)
                }
            } catch (e: Exception) {
                if (running) {
                    e.printStackTrace()
                }
            }
        }

        serverSocket.close()
        threadPool.shutdown()
    }

    private fun handleClient(clientSocket: java.net.Socket) {
        try {
            clientSocket.use { socket ->
                socket.soTimeout = 30000
                val inputStream = socket.getInputStream()
                val outputStream = socket.getOutputStream()

                val requestBuilder = StringBuilder()
                val buffer = ByteArray(8192)
                var totalRead = 0
                var contentLength = 0
                var headersComplete = false

                val allBytes = java.io.ByteArrayOutputStream()

                while (true) {
                    val bytesRead = inputStream.read(buffer)
                    if (bytesRead == -1) break

                    allBytes.write(buffer, 0, bytesRead)
                    totalRead += bytesRead

                    val currentData = String(allBytes.toByteArray(), Charsets.UTF_8)

                    if (!headersComplete && currentData.contains("\r\n\r\n")) {
                        headersComplete = true

                        val headerPart = currentData.substringBefore("\r\n\r\n")
                        val contentLengthMatch = Regex("Content-Length: (\\d+)", RegexOption.IGNORE_CASE)
                            .find(headerPart)

                        contentLength = contentLengthMatch?.groupValues?.get(1)?.toInt() ?: 0

                        if (contentLength == 0) break

                        val headerEnd = currentData.indexOf("\r\n\r\n") + 4
                        val bodyReceived = totalRead - headerEnd

                        if (bodyReceived >= contentLength) break
                    }

                    if (headersComplete && contentLength == 0) break
                }

                val fullRequest = String(allBytes.toByteArray(), Charsets.UTF_8)

                val httpRequest = parser.parse(fullRequest.trim())

                if (httpRequest != null) {
                    val response = router.route(httpRequest)
                    outputStream.write(response.toByteArray(Charsets.UTF_8))
                    outputStream.flush()
                } else {
                    val badRequest = HttpResponse.create(400, "Bad Request", """{"error":"Malformed request"}""")
                    outputStream.write(badRequest.toByteArray(Charsets.UTF_8))
                    outputStream.flush()
                }
            }
        } catch (e: java.net.SocketTimeoutException) {
            println("Socket timeout")
        } catch (e: Exception) {
            println("Error handling client: ${e.message}")
            e.printStackTrace()
        }
    }

    fun stop() {
        running = false
    }
}