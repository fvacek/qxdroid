package org.qxqx.qxdroid

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class PublishLogEntry(
    val timestamp: Long,
    val target: String,
    val message: String,
    val isError: Boolean,
)

/** In-memory ring buffer of publish attempts (SHV signal, Qx pushReadCard, HTTP post). */
class PublishLog(private val capacity: Int = 500) {
    private val _entries = MutableStateFlow<List<PublishLogEntry>>(emptyList())
    val entries: StateFlow<List<PublishLogEntry>> = _entries.asStateFlow()

    fun info(target: String, message: String) = add(target, message, false)

    fun error(target: String, message: String) = add(target, message, true)

    fun clear() {
        _entries.value = emptyList()
    }

    private fun add(target: String, message: String, isError: Boolean) {
        val entry = PublishLogEntry(System.currentTimeMillis(), target, message, isError)
        _entries.update { (it + entry).takeLast(capacity) }
    }
}
