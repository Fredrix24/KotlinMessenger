package controller

import server.HttpRequest
import server.HttpResponse
import server.Logger
import service.Service
import com.google.gson.Gson
import com.google.gson.JsonObject

class Router {
    private val service = Service()
    private val gson = Gson()
    private val logger = Logger()

    fun route(request: HttpRequest): String {
        val path = request.path
        val method = request.method

        println("DEBUG: $method $path")

        return try {
            when {
                method == "GET" && path == "/" -> {
                    logger.log(method, path, null)
                    HttpResponse.create(200, "OK", """{"status":"Server is running","endpoints":["POST /register","POST /login","POST /messages","GET /messages","DELETE /messages/{id}"]}""")
                }
                method == "POST" && path == "/register" -> handleRegister(request)
                method == "POST" && path == "/login" -> handleLogin(request)
                method == "POST" && path == "/messages" -> handleCreateMessage(request)
                method == "GET" && path == "/messages" -> handleGetMessages(request)
                method == "DELETE" && path.startsWith("/messages/") -> handleDeleteMessage(request, path)
                else -> {
                    logger.log(method, path, null)
                    println("DEBUG: No route found for $method $path")
                    HttpResponse.create(404, "Not Found", """{"error":"Page not found","path":"$path","method":"$method"}""")
                }
            }
        } catch (e: Exception) {
            logger.log(method, path, null)
            e.printStackTrace()
            HttpResponse.create(500, "Internal Server Error", """{"error":"${e.message?.replace("\"", "\\\"")}"}""")
        }
    }

    private fun handleRegister(request: HttpRequest): String {
        val body = request.body ?: return HttpResponse.create(400, "Bad Request", """{"error":"Empty body"}""")

        try {
            val json = gson.fromJson(body, JsonObject::class.java)
            val username = json.get("username")?.asString ?: return HttpResponse.create(400, "Bad Request", """{"error":"Username required"}""")
            val password = json.get("password")?.asString ?: return HttpResponse.create(400, "Bad Request", """{"error":"Password required"}""")

            val result = service.register(username, password)
            logger.log("POST", "/register", username)

            return if (result.success) {
                HttpResponse.create(201, "Created", """{"message":"${result.message}"}""")
            } else {
                HttpResponse.create(400, "Bad Request", """{"error":"${result.message}"}""")
            }
        } catch (e: Exception) {
            return HttpResponse.create(400, "Bad Request", """{"error":"Invalid JSON format"}""")
        }
    }

    private fun handleLogin(request: HttpRequest): String {
        val body = request.body ?: return HttpResponse.create(400, "Bad Request", """{"error":"Empty body"}""")

        try {
            val json = gson.fromJson(body, JsonObject::class.java)
            val username = json.get("username")?.asString ?: return HttpResponse.create(400, "Bad Request", """{"error":"Username required"}""")
            val password = json.get("password")?.asString ?: return HttpResponse.create(400, "Bad Request", """{"error":"Password required"}""")

            val token = service.login(username, password)
            logger.log("POST", "/login", username)

            return if (token != null) {
                HttpResponse.create(200, "OK", """{"token":"$token"}""")
            } else {
                HttpResponse.create(401, "Unauthorized", """{"error":"Invalid credentials"}""")
            }
        } catch (e: Exception) {
            return HttpResponse.create(400, "Bad Request", """{"error":"Invalid JSON format"}""")
        }
    }

    private fun handleCreateMessage(request: HttpRequest): String {
        val authHeader = request.headers["Authorization"]
            ?: return HttpResponse.create(401, "Unauthorized", """{"error":"No authorization header"}""")

        if (!authHeader.startsWith("Bearer ")) {
            return HttpResponse.create(401, "Unauthorized", """{"error":"Invalid authorization format"}""")
        }

        val token = authHeader.removePrefix("Bearer ")
        val session = service.validateToken(token)
            ?: return HttpResponse.create(401, "Unauthorized", """{"error":"Invalid token"}""")

        val body = request.body ?: return HttpResponse.create(400, "Bad Request", """{"error":"Empty body"}""")


        println("DEBUG: Received body: '$body'")
        println("DEBUG: Body bytes: ${body.toByteArray(Charsets.UTF_8).joinToString()}")

        try {
            val json = gson.fromJson(body, JsonObject::class.java)
            val text = json.get("text")?.asString
                ?: return HttpResponse.create(400, "Bad Request", """{"error":"Text required"}""")

            val message = service.createMessage(session.username, text)
            logger.log("POST", "/messages", session.username)

            return HttpResponse.create(201, "Created", gson.toJson(message))
        } catch (e: Exception) {
            println("DEBUG: JSON parse error: ${e.message}")
            e.printStackTrace()
            return HttpResponse.create(400, "Bad Request", """{"error":"Invalid JSON format"}""")
        }
    }

    private fun handleGetMessages(request: HttpRequest): String {
        val authHeader = request.headers["Authorization"]
            ?: return HttpResponse.create(401, "Unauthorized", """{"error":"No authorization header"}""")

        if (!authHeader.startsWith("Bearer ")) {
            return HttpResponse.create(401, "Unauthorized", """{"error":"Invalid authorization format"}""")
        }

        val token = authHeader.removePrefix("Bearer ")
        val session = service.validateToken(token)
            ?: return HttpResponse.create(401, "Unauthorized", """{"error":"Invalid token"}""")

        val messages = service.getAllMessages()
        logger.log("GET", "/messages", session.username)

        val json = gson.toJson(messages)
        println("DEBUG: Sending messages JSON: $json")

        return HttpResponse.create(200, "OK", json)
    }

    private fun handleDeleteMessage(request: HttpRequest, path: String): String {
        val authHeader = request.headers["Authorization"]
            ?: return HttpResponse.create(401, "Unauthorized", """{"error":"No authorization header"}""")

        if (!authHeader.startsWith("Bearer ")) {
            return HttpResponse.create(401, "Unauthorized", """{"error":"Invalid authorization format"}""")
        }

        val token = authHeader.removePrefix("Bearer ")
        val session = service.validateToken(token)
            ?: return HttpResponse.create(401, "Unauthorized", """{"error":"Invalid token"}""")

        val messageId = try {
            path.removePrefix("/messages/").toInt()
        } catch (e: Exception) {
            return HttpResponse.create(400, "Bad Request", """{"error":"Invalid message ID"}""")
        }

        val (success, message) = service.deleteMessage(messageId, session.username)
        logger.log("DELETE", path, session.username)

        return if (success) {
            HttpResponse.create(200, "OK", """{"message":"$message"}""")
        } else {
            when {
                message.contains("not found") -> HttpResponse.create(404, "Not Found", """{"error":"$message"}""")
                message.contains("Forbidden") -> HttpResponse.create(403, "Forbidden", """{"error":"$message"}""")
                else -> HttpResponse.create(400, "Bad Request", """{"error":"$message"}""")
            }
        }
    }
}