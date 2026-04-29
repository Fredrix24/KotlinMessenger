package server

data class HttpRequest(
    val method: String,
    val path: String,
    val headers: Map<String, String>,
    val body: String?
)

class HttpParser {
    fun parse(request: String): HttpRequest? {
        try {
            if (request.isEmpty()) return null

            val parts = request.split("\r\n\r\n", limit = 2)
            val headerSection = parts[0]
            val bodySection = if (parts.size > 1) parts[1] else ""

            val headerLines = headerSection.split("\r\n")
            if (headerLines.isEmpty()) return null

            val requestLine = headerLines[0].split(" ")
            if (requestLine.size < 2) return null

            val method = requestLine[0]
            val path = requestLine[1]

            val headers = mutableMapOf<String, String>()
            for (i in 1 until headerLines.size) {
                val line = headerLines[i]
                val colonIndex = line.indexOf(": ")
                if (colonIndex > 0) {
                    val key = line.substring(0, colonIndex)
                    val value = line.substring(colonIndex + 2)
                    headers[key] = value
                }
            }

            val body = if (bodySection.isNotEmpty() && bodySection != "\r\n") {
                bodySection.trim()
            } else null

            return HttpRequest(method, path, headers, body)
        } catch (e: Exception) {
            e.printStackTrace()
            return null
        }
    }
}