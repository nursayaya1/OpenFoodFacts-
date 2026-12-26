package kz.sukaloriya.core

import androidx.annotation.StringRes
import com.google.gson.JsonParseException
import com.google.gson.stream.MalformedJsonException
import kz.sukaloriya.R
import retrofit2.HttpException
import java.io.IOException
import java.io.InterruptedIOException

/** Пайдаланушыға көрсетілетін қателер. */
enum class AppError(@StringRes val messageRes: Int) {
    NO_INTERNET(R.string.error_no_internet),
    TIMEOUT(R.string.error_timeout),
    TOO_MANY_REQUESTS(R.string.error_too_many),
    SERVER(R.string.error_server),
    BAD_RESPONSE(R.string.error_bad_response),
}

/**
 * Желі қатесін [AppError]-ға айналдырады.
 * Белгісіз қате (мысалы, корутинаның тоқтатылуы) үшін null қайтарады: оны жасыруға болмайды.
 */
fun Throwable.toAppError(): AppError? = when (this) {
    // Бұл екеуі де IOException-ның мұрагері, сондықтан одан бұрын тексеріледі.
    is InterruptedIOException -> AppError.TIMEOUT
    is MalformedJsonException -> AppError.BAD_RESPONSE
    is IOException -> AppError.NO_INTERNET
    is HttpException -> if (code() == 429) AppError.TOO_MANY_REQUESTS else AppError.SERVER
    is JsonParseException -> AppError.BAD_RESPONSE
    else -> null
}
