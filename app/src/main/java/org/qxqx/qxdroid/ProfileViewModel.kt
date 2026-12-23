package org.qxqx.qxdroid

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ProfileViewModel(application: Application) : AndroidViewModel(application) {
    private val appSettings = AppSettings(application)

    val sender: StateFlow<String> = appSettings.sender
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = DEFAULT_SENDER
        )

    fun saveSender(sender: String) {
        viewModelScope.launch {
            appSettings.saveSender(sender)
        }
    }
}
