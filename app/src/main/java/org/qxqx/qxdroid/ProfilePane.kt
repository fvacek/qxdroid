package org.qxqx.qxdroid

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun ProfilePane(
    viewModel: ProfileViewModel,
    modifier: Modifier = Modifier
) {
    val savedSender by viewModel.sender.collectAsState()
    var sender by remember { mutableStateOf(savedSender) }

    LaunchedEffect(savedSender) {
        sender = savedSender
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = sender,
            onValueChange = {
                sender = it
                viewModel.saveSender(it)
            },
            label = { Text("Sender") },
            placeholder = { Text("e.g. finish") },
            supportingText = { Text("Sent with read cards to the Qx server") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
    }
}
