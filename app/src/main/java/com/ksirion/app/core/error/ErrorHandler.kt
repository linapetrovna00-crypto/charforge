package com.ksirion.app.core.error

import android.util.Log

/**
 * Трёхуровневая обработка ошибок (ТЗ «Пункт 8»):
 * 1. мягкая — проблема решается сама, показывается спокойное сообщение;
 * 2. настойчивая — нужен повтор действия, сообщаем и предлагаем повторить;
 * 3. критическая — сохраняем данные и показываем экран восстановления.
 */
enum class Severity { МЯГКАЯ, НАСТОЙЧИВАЯ, КРИТИЧЕСКАЯ }

data class AppError(
    val severity: Severity,
    val userMessage: String,
    val cause: Throwable? = null
)

class ErrorHandler {

    /** Подписчики из UI получают ошибки для показа. */
    private val listeners = mutableListOf<(AppError) -> Unit>()

    fun addListener(listener: (AppError) -> Unit) {
        listeners.add(listener)
    }

    fun handle(severity: Severity, userMessage: String, cause: Throwable? = null) {
        val error = AppError(severity, userMessage, cause)
        when (severity) {
            Severity.МЯГКАЯ -> Log.w(TAG, userMessage, cause)
            Severity.НАСТОЙЧИВАЯ -> Log.w(TAG, userMessage, cause)
            Severity.КРИТИЧЕСКАЯ -> Log.e(TAG, userMessage, cause)
        }
        listeners.forEach { it(error) }
    }

    /** Оборачивает исполнение: мягкий уровень для ожидаемых сбоев. */
    suspend fun <T> soft(userMessage: String, block: suspend () -> T): T? = try {
        block()
    } catch (e: Exception) {
        handle(Severity.МЯГКАЯ, userMessage, e)
        null
    }

    /** Настойчивый уровень: ретраит действие до трёх раз. */
    suspend fun <T> persistent(userMessage: String, maxRetries: Int = 3, block: suspend () -> T): T? {
        repeat(maxRetries) { attempt ->
            try {
                return block()
            } catch (e: Exception) {
                handle(Severity.НАСТОЙЧИВАЯ, "$userMessage (попытка ${attempt + 1} из $maxRetries)", e)
            }
        }
        return null
    }

    private companion object {
        const val TAG = "KsirionError"
    }
}
