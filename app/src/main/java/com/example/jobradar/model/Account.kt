package com.example.jobradar.model

/** Под этим номером хранятся отклики того, кто пользуется приложением без аккаунта. */
const val GUEST_ID = 0L

data class Account(
    val id: Long,
    val name: String,
    val email: String,
    /** Желаемая должность: с неё начинается поиск после входа. */
    val desiredJob: String,
)

enum class AuthError { EMPTY_NAME, BAD_EMAIL, SHORT_PASSWORD, EMAIL_TAKEN, WRONG_LOGIN }
