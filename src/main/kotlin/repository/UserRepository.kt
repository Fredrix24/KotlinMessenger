package repository

import data.User
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.io.File
import java.util.concurrent.locks.ReentrantReadWriteLock

class UserRepository {
    private val file = File("users.json")
    private val gson = Gson()
    private val lock = ReentrantReadWriteLock()
    private val users: MutableList<User> = loadUsers()

    private fun loadUsers(): MutableList<User> {
        if (!file.exists()) {
            file.createNewFile()
            file.writeText("[]", Charsets.UTF_8)
            return mutableListOf()
        }
        val type = object : TypeToken<MutableList<User>>() {}.type
        return gson.fromJson(file.readText(Charsets.UTF_8), type) ?: mutableListOf()
    }

    private fun saveUsers() {
        lock.writeLock().lock()
        try {
            file.writeText(gson.toJson(users), Charsets.UTF_8)
        } finally {
            lock.writeLock().unlock()
        }
    }

    fun findByUsername(username: String): User? {
        lock.readLock().lock()
        try {
            return users.find { it.username == username }
        } finally {
            lock.readLock().unlock()
        }
    }

    fun save(user: User): Boolean {
        if (findByUsername(user.username) != null) {
            return false
        }
        lock.writeLock().lock()
        try {
            users.add(user)
            saveUsers()
            return true
        } finally {
            lock.writeLock().unlock()
        }
    }
}