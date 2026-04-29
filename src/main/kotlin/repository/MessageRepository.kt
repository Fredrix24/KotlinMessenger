package repository

import data.Message
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.locks.ReentrantReadWriteLock

class MessageRepository {
    private val file = File("messages.json")
    private val gson = Gson()
    private val lock = ReentrantReadWriteLock()
    private val messages: MutableList<Message> = loadMessages()
    private val idCounter = AtomicInteger(
        messages.maxOfOrNull { it.id } ?: 0
    )

    private fun loadMessages(): MutableList<Message> {
        if (!file.exists()) {
            file.createNewFile()
            file.writeText("[]", Charsets.UTF_8)
            return mutableListOf()
        }
        val type = object : TypeToken<MutableList<Message>>() {}.type
        return gson.fromJson(file.readText(Charsets.UTF_8), type) ?: mutableListOf()
    }

    private fun saveMessages() {
        lock.writeLock().lock()
        try {
            file.writeText(gson.toJson(messages), Charsets.UTF_8)
        } finally {
            lock.writeLock().unlock()
        }
    }

    fun findAll(): List<Message> {
        lock.readLock().lock()
        try {
            return messages.toList()
        } finally {
            lock.readLock().unlock()
        }
    }

    fun findById(id: Int): Message? {
        lock.readLock().lock()
        try {
            return messages.find { it.id == id }
        } finally {
            lock.readLock().unlock()
        }
    }

    fun save(author: String, text: String): Message {
        val message = Message(
            id = idCounter.incrementAndGet(),
            author = author,
            text = text,
            createdAt = LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)
        )
        lock.writeLock().lock()
        try {
            messages.add(message)
            saveMessages()
            return message
        } finally {
            lock.writeLock().unlock()
        }
    }

    fun deleteById(id: Int): Boolean {
        lock.writeLock().lock()
        try {
            val removed = messages.removeAll { it.id == id }
            if (removed) saveMessages()
            return removed
        } finally {
            lock.writeLock().unlock()
        }
    }
}