import server.HttpServer

fun main() {
    val server = HttpServer(port = 8080, poolSize = 10)

    Runtime.getRuntime().addShutdownHook(Thread {
        println("\nShutting down server...")
        server.stop()
    })

    server.start()
}