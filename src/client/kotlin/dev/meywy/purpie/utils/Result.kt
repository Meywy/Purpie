package dev.meywy.purpie.utils

/**
 * A type that represents a value of one of two possible types (a disjoint union).
 * An instance of Result is either an instance of Success or Failure.
 *
 * Used for handling async operations and their results in a type-safe manner.
 */
sealed class Result<out T> {
    /**
     * Success case: contains the successful result data
     */
    data class Success<T>(val data: T) : Result<T>()

    /**
     * Failure case: contains error information
     *
     * @param error Human-readable error message
     * @param exception Optional exception that caused the failure
     */
    data class Failure(
        val error: String,
        val exception: Throwable? = null
    ) : Result<Nothing>()

    /**
     * Transform the success value if this is a Success, otherwise pass through Failure
     */
    fun <R> map(transform: (T) -> R): Result<R> = when (this) {
        is Success -> Success(transform(data))
        is Failure -> this
    }

    /**
     * Flatmap allows chaining Result-returning operations
     */
    fun <R> flatMap(transform: (T) -> Result<R>): Result<R> = when (this) {
        is Success -> transform(data)
        is Failure -> this
    }

    /**
     * Execute a block if this is a Success and return this for chaining
     */
    inline fun onSuccess(block: (T) -> Unit): Result<T> {
        if (this is Success) block(data)
        return this
    }

    /**
     * Execute a block if this is a Failure and return this for chaining
     */
    inline fun onFailure(block: (error: String, exception: Throwable?) -> Unit): Result<T> {
        if (this is Failure) block(error, exception)
        return this
    }

    /**
     * Get the success value or null if this is a Failure
     */
    fun getOrNull(): T? = (this as? Success)?.data

    /**
     * Get the success value or the provided default if this is a Failure
     */
    fun getOrElse(default: @UnsafeVariance T): T = (this as? Success)?.data ?: default

    /**
     * Check if this is a Success
     */
    fun isSuccess(): Boolean = this is Success

    /**
     * Check if this is a Failure
     */
    fun isFailure(): Boolean = this is Failure

    /**
     * Execute a block with different handling for Success and Failure
     */
    inline fun <R> fold(
        onSuccess: (T) -> R,
        onFailure: (error: String, exception: Throwable?) -> R
    ): R = when (this) {
        is Success -> onSuccess(data)
        is Failure -> onFailure(error, exception)
    }

    companion object {
        /**
         * Create a Success result
         */
        fun <T> success(data: T): Result<T> = Success(data)

        /**
         * Create a Failure result
         */
        fun <T> failure(error: String, exception: Throwable? = null): Result<T> =
            Failure(error, exception)

        /**
         * Try to execute a block and wrap result or exception in Result
         */
        inline fun <T> of(block: () -> T): Result<T> = try {
            Success(block())
        } catch (e: Exception) {
            Failure("Exception occurred: ${e.message}", e)
        }
    }
}

/**
 * Extension function to convert nullable value to Result
 */
fun <T> T?.toResultOrNull(): Result<T> =
    if (this != null) Result.Success(this) else Result.Failure("Value is null")

/**
 * Extension function to convert nullable value to Result with custom error
 */
fun <T> T?.toResultOrError(error: String): Result<T> =
    if (this != null) Result.Success(this) else Result.Failure(error)
