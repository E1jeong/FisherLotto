package com.queentech.data.util

import kotlin.coroutines.cancellation.CancellationException

/**
 * Wraps a repository call in [Result] like [runCatching], but rethrows
 * [CancellationException] so a cancelled caller stays cancelled instead of
 * running its failure branch.
 */
internal inline fun <T> resultOf(block: () -> T): Result<T> =
    try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
