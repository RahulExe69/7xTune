package com.metrolist.music.viewmodels

import com.metrolist.music.utils.reportException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Content and loading are independent: only a valid candidate establishes/replaces a shelf. */
data class ShelfState<T>(
    val items: List<T> = emptyList(),
    val hasLoadedOnce: Boolean = false,
    val isRefreshing: Boolean = false,
)

internal open class ShelfLoader<T>(private val idOf: (T) -> Any) {
    private val mutableState = MutableStateFlow(ShelfState<T>())
    val state = mutableState.asStateFlow()
    private val lock = Any()
    private var generation = 0L
    private var activeJob: Job? = null

    suspend fun load(candidate: suspend (publishInitial: (List<T>) -> Boolean) -> List<T>) = coroutineScope {
        val job = currentCoroutineContext()[Job]
        val request = synchronized(lock) {
            activeJob?.takeIf { it != job }?.cancel()
            activeJob = job
            mutableState.value = state.value.copy(isRefreshing = true)
            ++generation
        }
        fun publish(items: List<T>, initialOnly: Boolean = false): Boolean = synchronized(lock) {
            if (request != generation || job?.isActive != true) return false
            if (initialOnly && state.value.hasLoadedOnce) return false
            val valid = items.distinctBy(idOf)
            if (valid.isEmpty()) return false
            mutableState.value = ShelfState(valid, hasLoadedOnce = true, isRefreshing = true)
            true
        }
        try {
            val items = candidate { publish(it, initialOnly = true) }
            currentCoroutineContext().ensureActive()
            publish(items)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            reportException(e)
        } finally {
            synchronized(lock) {
                if (request == generation) {
                    mutableState.value = state.value.copy(isRefreshing = false)
                    activeJob = null
                }
            }
        }
    }
}
