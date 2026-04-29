package server

import java.io.File
import java.io.FileWriter
import java.io.PrintWriter
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.concurrent.locks.ReentrantLock

class Logger {
    private val logFile = File("server.log")
    private val lock = ReentrantLock()
    private val formatter = DateTimeFormatter.ISO_LOCAL_DATE_TIME

    fun log(method: String, path: String, user: String?) {
        val timestamp = LocalDateTime.now().format(formatter)
        val userStr = user ?: "guest"
        val logEntry = "$timestamp | $method | $path | $userStr"

        lock.lock()
        try {
            java.io.OutputStreamWriter(
                java.io.FileOutputStream(logFile, true),
                Charsets.UTF_8
            ).use { writer ->
                writer.write(logEntry + "\n")
                writer.flush()
            }
        } finally {
            lock.unlock()
        }
        println(logEntry)
    }
}