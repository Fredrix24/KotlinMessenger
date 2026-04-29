package repository

import data.Session
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.io.File
import java.util.concurrent.locks.ReentrantReadWriteLock

class SessionRepository {
    private val file = File("sessions.json")
    private val gson = Gson()
    private val lock = ReentrantReadWriteLock()
    private val sessions: MutableList<Session> = loadSessions()

    private fun loadSessions(): MutableList<Session> {
        if (!file.exists()) {
            file.createNewFile()
            file.writeText("[]", Charsets.UTF_8)
            return mutableListOf()
        }
        val type = object : TypeToken<MutableList<Session>>() {}.type
        return gson.fromJson(file.readText(Charsets.UTF_8), type) ?: mutableListOf()
    }

    private fun saveSessions() {
        lock.writeLock().lock()
        try {
            file.writeText(gson.toJson(sessions), Charsets.UTF_8)
        } finally {
            lock.writeLock().unlock()
        }
    }

    fun findByToken(token: String): Session? {
        lock.readLock().lock()
        try {
            return sessions.find { it.token == token }
        } finally {
            lock.readLock().unlock()
        }
    }

    fun save(session: Session) {
        lock.writeLock().lock()
        try {
            sessions.add(session)
            saveSessions()
        } finally {
            lock.writeLock().unlock()
        }
    }

    fun deleteByUsername(username: String) {
        lock.writeLock().lock()
        try {
            sessions.removeAll { it.username == username }
            saveSessions()
        } finally {
            lock.writeLock().unlock()
        }
    }
}