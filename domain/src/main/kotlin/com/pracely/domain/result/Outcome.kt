package com.pracely.domain.result

/**
 * Functional result without throwing for expected domain failures.
 */
sealed class Outcome<out T> {
    data class Success<T>(val value: T) : Outcome<T>()
    data class Failure(val error: DomainError) : Outcome<Nothing>()

    inline fun <R> map(transform: (T) -> R): Outcome<R> = when (this) {
        is Success -> Success(transform(value))
        is Failure -> this
    }

    inline fun onSuccess(block: (T) -> Unit): Outcome<T> {
        if (this is Success) block(value)
        return this
    }

    inline fun onFailure(block: (DomainError) -> Unit): Outcome<T> {
        if (this is Failure) block(error)
        return this
    }
}

sealed class DomainError {
    data class Network(val message: String? = null) : DomainError()
    data class NotFound(val message: String? = null) : DomainError()
    data class Parse(val message: String? = null) : DomainError()
    data class Blocked(val message: String? = null) : DomainError()
    data class Unsupported(val message: String? = null) : DomainError()
    data class Validation(val message: String) : DomainError()
    data class Unknown(val message: String? = null, val cause: Throwable? = null) : DomainError()
}

sealed class RefreshOutcome {
    data object Unchanged : RefreshOutcome()
    data class Updated(val statusChanged: Boolean) : RefreshOutcome()
    data class Failed(val error: DomainError) : RefreshOutcome()

    /** Refresh was not attempted (data fresh enough, or the courier is cooling down). */
    data object Skipped : RefreshOutcome()
}
