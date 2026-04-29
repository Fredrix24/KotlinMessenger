package service

import data.User
import data.Session
import data.Message
import repository.UserRepository
import repository.SessionRepository
import repository.MessageRepository
import java.util.UUID

class Service {
    private val userRepo = UserRepository()
    private val sessionRepo = SessionRepository()
    private val messageRepo = MessageRepository()

    data class RegisterResult(val success: Boolean, val message: String)

    fun register(username: String, password: String): RegisterResult {
        if (username.isBlank() || password.isBlank()) {
            return RegisterResult(false, "Имя или пароль не должны быть пустыми!")
        }
        if (username.length < 3) {
            return RegisterResult(false, "Имя должно иметь хотя бы 3 символа!")
        }
        if (password.length < 3) {
            return RegisterResult(false, "Пароль должно иметь хотя бы 3 символа!")
        }

        val user = User(username, password)
        return if (userRepo.save(user)) {
            RegisterResult(true, "Успешная регистрация!")
        } else {
            RegisterResult(false, "Пользователь уже существует!")
        }
    }

    fun login(username: String, password: String): String? {
        val user = userRepo.findByUsername(username) ?: return null
        if (user.password != password) return null

        val token = UUID.randomUUID().toString()
        sessionRepo.deleteByUsername(username)
        sessionRepo.save(Session(token, username))
        return token
    }

    fun validateToken(token: String): Session? {
        return sessionRepo.findByToken(token)
    }

    fun createMessage(author: String, text: String): Message {
        return messageRepo.save(author, text)
    }

    fun getAllMessages(): List<Message> {
        return messageRepo.findAll()
    }

    fun deleteMessage(messageId: Int, username: String): Pair<Boolean, String> {
        val message = messageRepo.findById(messageId)
            ?: return Pair(false, "Сообщение не найдено!")

        if (message.author != username) {
            return Pair(false, "Вы можете удалять только свои сообщения!")
        }

        return if (messageRepo.deleteById(messageId)) {
            Pair(true, "Сообщение удалено!")
        } else {
            Pair(false, "Ошибка в удалении сообщения!")
        }
    }
}