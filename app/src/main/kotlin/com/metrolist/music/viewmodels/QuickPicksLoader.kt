/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.viewmodels

import com.metrolist.music.utils.reportException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

internal class QuickPicksLoader<T>(
    private val limit: Int = 20,
    private val shuffle: (List<T>) -> List<T> = { it.shuffled() },
    private val idOf: (T) -> Any,
) : ShelfLoader<T>(idOf) {
    suspend fun load(
        local: suspend () -> List<T>,
        similar: suspend () -> List<T>,
    ) = load { publishInitial ->
        coroutineScope {
            val localDeferred = async { available(local) }
            val similarDeferred = async { available(similar) }
            val localItems = localDeferred.await().distinctBy(idOf)
            val initial = if (!state.value.hasLoadedOnce) shuffle(localItems).take(limit) else emptyList()
            val publishedLocal = publishInitial(initial)
            val similarItems = similarDeferred.await()

            // Enrichment may append to first content, but never rearranges what just appeared.
            if (publishedLocal) {
                (initial + similarItems).distinctBy(idOf).take(limit)
            } else {
                shuffle((localItems + similarItems).distinctBy(idOf)).take(limit)
            }
        }
    }

    private suspend fun available(source: suspend () -> List<T>): List<T> =
        try {
            source()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            reportException(e)
            emptyList()
        }
}
