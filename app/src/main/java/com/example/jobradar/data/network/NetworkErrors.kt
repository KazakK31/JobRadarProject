package com.example.jobradar.data.network

import com.example.jobradar.model.LoadError
import com.google.gson.JsonParseException
import com.google.gson.stream.MalformedJsonException
import java.io.EOFException
import java.io.IOException
import java.io.InterruptedIOException
import retrofit2.HttpException

/** Сервер ответил, но в ответе нет нужных данных. */
class BadDataException(message: String) : Exception(message)

/** Переводит исключение в причину, которую можно показать пользователю. */
fun Throwable.toLoadError(): LoadError = when (this) {
    is HttpException -> httpError(code())
    is InterruptedIOException -> LoadError.TIMEOUT // SocketTimeoutException его наследник
    // MalformedJsonException и EOFException тоже IOException, поэтому проверяем их раньше.
    is JsonParseException, is MalformedJsonException, is EOFException, is BadDataException ->
        LoadError.BAD_DATA
    is IOException -> LoadError.NO_INTERNET
    else -> LoadError.BAD_DATA
}

internal fun httpError(code: Int): LoadError = when (code) {
    401, 403 -> LoadError.NO_ACCESS
    429 -> LoadError.TOO_MANY_REQUESTS
    else -> LoadError.SERVER
}
