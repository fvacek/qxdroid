package org.qxqx.qxdroid

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import org.qxqx.qxdroid.shv.ShvViewModel

@Composable
fun ShvPane(
    viewModel: ShvViewModel,
    modifier: Modifier = Modifier
) {
    val connectionStatus by viewModel.connectionStatus.collectAsState()
    val connectionParams by viewModel.connectionParams.collectAsState()
    val httpPostParams by viewModel.httpPostParams.collectAsState()
    val postQxEnabled by viewModel.postQxEnabled.collectAsState()
    val publishLog by viewModel.publishLog.collectAsState()
    var showLog by remember { mutableStateOf(false) }

    if (showLog) {
        PublishLogDialog(
            entries = publishLog,
            onClear = { viewModel.clearPublishLog() },
            onDismiss = { showLog = false },
        )
    }

    var host by remember { mutableStateOf(connectionParams.host) }
    var port by remember { mutableStateOf(connectionParams.port) }
    var user by remember { mutableStateOf(connectionParams.user) }
    var password by remember { mutableStateOf(connectionParams.password) }
    var apiToken by remember { mutableStateOf(connectionParams.apiToken) }
    var preset by remember { mutableStateOf(connectionParams.preset) }
    var postUrl by remember { mutableStateOf(httpPostParams.url) }
    var postEnabled by remember { mutableStateOf(httpPostParams.enabled) }

    LaunchedEffect(connectionParams) {
        host = connectionParams.host
        port = connectionParams.port
        user = connectionParams.user
        password = connectionParams.password
        apiToken = connectionParams.apiToken
        preset = connectionParams.preset
    }

    LaunchedEffect(httpPostParams) {
        postUrl = httpPostParams.url
        postEnabled = httpPostParams.enabled
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = postEnabled,
                onCheckedChange = {
                    postEnabled = it
                    viewModel.saveHttpPostParams(HttpPostParams(postUrl, it))
                }
            )
            Text("Post to HTTP server")
        }
        OutlinedTextField(
            value = postUrl,
            onValueChange = {
                postUrl = it
                viewModel.saveHttpPostParams(HttpPostParams(it, postEnabled))
            },
            label = { Text("URL") },
            placeholder = { Text("https://example.com/readout") },
            modifier = Modifier.fillMaxWidth(),
            enabled = postEnabled,
            singleLine = true
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = postQxEnabled,
                onCheckedChange = { viewModel.savePostQxEnabled(it) }
            )
            Text("Post to Qx server")
        }
        if (postQxEnabled) {
            Text(
                text = connectionStatus.toString(),
                color = Color.White,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(connectionStatus.color())
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }
        if (connectionStatus !is ConnectionStatus.Connected) {
            PresetDropdown(
                selected = preset,
                onPresetSelected = { selected ->
                    preset = selected
                    if (selected != null && !selected.hasFixedConnection) {
                        host = selected.host
                        port = selected.port
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = postQxEnabled
            )
            if (preset?.hasFixedConnection != true) {
                OutlinedTextField(
                    value = host,
                    onValueChange = {
                        host = it
                        preset = null
                    },
                    label = { Text("Host") },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = postQxEnabled
                )
                OutlinedTextField(
                    value = port,
                    onValueChange = {
                        port = it
                        preset = null
                    },
                    label = { Text("Port") },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = postQxEnabled
                )
                OutlinedTextField(
                    value = user,
                    onValueChange = { user = it },
                    label = { Text("User") },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = postQxEnabled
                )
                PasswordTextField(
                    value = password,
                    onValueChange = { password = it },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = postQxEnabled
                )
            }
            OutlinedTextField(
                value = apiToken,
                onValueChange = { apiToken = it },
                label = { Text("API token") },
                modifier = Modifier.fillMaxWidth(),
                enabled = postQxEnabled
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
        ) {
            val errorCount = publishLog.count { it.isError }
            OutlinedButton(onClick = { showLog = true }) {
                Text(if (errorCount > 0) "Show log ($errorCount errors)" else "Show log")
            }
            if (connectionStatus !is ConnectionStatus.Connected) {
                Button(
                    onClick = {
                        val params = ShvConnectionParams(host, port, user, password, apiToken, preset)
                        viewModel.connect(params)
                    },
                    enabled = postQxEnabled
                ) {
                    Text("Connect")
                }
            } else {
                Button(
                    onClick = { viewModel.disconnect() },
                    enabled = postQxEnabled
                ) {
                    Text("Disconnect")
                }
            }
        }
    }
}

@Composable
fun PublishLogDialog(
    entries: List<PublishLogEntry>,
    onClear: () -> Unit,
    onDismiss: () -> Unit,
) {
    var errorsOnly by remember { mutableStateOf(false) }
    val timeFormat = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }
    val shown = entries
        .filter { !errorsOnly || it.isError }
        .asReversed()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Publish log") },
        text = {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = errorsOnly, onCheckedChange = { errorsOnly = it })
                    Text("Errors only")
                }
                if (shown.isEmpty()) {
                    Text(
                        if (errorsOnly) "No errors" else "Log is empty",
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    SelectionContainer {
                        LazyColumn(modifier = Modifier.heightIn(max = 400.dp)) {
                            items(shown) { entry ->
                                Text(
                                    text = "${timeFormat.format(Date(entry.timestamp))} [${entry.target}] ${entry.message}",
                                    color = if (entry.isError) MaterialTheme.colorScheme.error
                                    else MaterialTheme.colorScheme.onSurface,
                                    fontFamily = FontFamily.Monospace,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(vertical = 4.dp)
                                )
                                HorizontalDivider()
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
        dismissButton = {
            TextButton(onClick = onClear, enabled = entries.isNotEmpty()) { Text("Clear") }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PresetDropdown(
    selected: ShvConnectionPreset?,
    onPresetSelected: (ShvConnectionPreset?) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded && enabled,
        onExpandedChange = { if (enabled) expanded = it },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = selected?.label ?: "Custom",
            onValueChange = {},
            readOnly = true,
            enabled = enabled,
            singleLine = true,
            label = { Text("Preset") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled)
        )
        ExposedDropdownMenu(
            expanded = expanded && enabled,
            onDismissRequest = { expanded = false }
        ) {
            ShvConnectionPreset.entries.forEach { preset ->
                DropdownMenuItem(
                    text = {
                        Text(
                            if (preset.hasFixedConnection) preset.label
                            else "${preset.label}  (${preset.host}:${preset.port})"
                        )
                    },
                    onClick = {
                        onPresetSelected(preset)
                        expanded = false
                    },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding
                )
            }
            DropdownMenuItem(
                text = { Text("Custom") },
                onClick = {
                    onPresetSelected(null)
                    expanded = false
                },
                contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding
            )
        }
    }
}

@Composable
fun PasswordTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String = "Password",
    enabled: Boolean = true,
) {
    var passwordVisible by remember { mutableStateOf(false) }

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        enabled = enabled,
        label = { Text(label) },
        singleLine = true,
        visualTransformation = if (passwordVisible)
            VisualTransformation.None
        else
            PasswordVisualTransformation(),
        trailingIcon = {
            val icon = if (passwordVisible)
                Icons.Default.Visibility
            else
                Icons.Default.VisibilityOff

            val description = if (passwordVisible) "Hide password" else "Show password"

            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                Icon(imageVector = icon, contentDescription = description)
            }
        }
    )
}
