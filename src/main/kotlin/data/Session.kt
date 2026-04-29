package data

data class Session(
    val token: String,
    val username: String,
    val createdAt: Long = System.currentTimeMillis()
)