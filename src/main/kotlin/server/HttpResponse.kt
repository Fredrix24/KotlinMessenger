package server

class HttpResponse {
    companion object {
        fun create(statusCode: Int, statusText: String, body: String?, additionalHeaders: Map<String, String> = emptyMap()): String {
            val responseBuilder = StringBuilder()
            responseBuilder.append("HTTP/1.1 $statusCode $statusText\r\n")
            responseBuilder.append("Content-Type: application/json; charset=utf-8\r\n")

            additionalHeaders.forEach { (key, value) ->
                responseBuilder.append("$key: $value\r\n")
            }

            if (body != null) {
                val bodyBytes = body.toByteArray(Charsets.UTF_8)
                responseBuilder.append("Content-Length: ${bodyBytes.size}\r\n")
                responseBuilder.append("\r\n")
                responseBuilder.append(body)
            } else {
                responseBuilder.append("Content-Length: 0\r\n")
                responseBuilder.append("\r\n")
            }

            return responseBuilder.toString()
        }
    }
}