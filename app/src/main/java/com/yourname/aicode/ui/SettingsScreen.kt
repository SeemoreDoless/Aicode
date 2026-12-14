package com.yourname.aicode.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yourname.aicode.ai.EndpointProfile
import com.yourname.aicode.ai.ModelEntry
import com.yourname.aicode.ai.ParamProfile
import com.yourname.aicode.viewmodel.AppViewModel
import java.util.UUID

@Composable
fun SettingsScreen(vm: AppViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    var editing: EndpointProfile? by remember { mutableStateOf(null) }
    var newKey by remember { mutableStateOf("") }
    var newModelName by remember { mutableStateOf("") }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Settings",
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { vm.showSettings(false) }) {
                    Icon(Icons.Default.Close, contentDescription = null)
                }
            }
            Spacer(Modifier.height(16.dp))

            Text("Endpoints", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            state.profiles.forEach { p ->
                Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Column(Modifier.padding(12.dp)) {
                        Text(p.name, style = MaterialTheme.typography.titleSmall)
                        Text(
                            p.baseUrl,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row {
                            TextButton(onClick = { vm.setActiveProfile(p.id) }) {
                                Text(if (state.activeProfileId == p.id) "✓ Active" else "Set active")
                            }
                            TextButton(onClick = {
                                editing = p
                                newKey = ""
                            }) {
                                Text("Edit")
                            }
                            TextButton(onClick = { vm.deleteProfile(p.id) }) {
                                Text("Delete")
                            }
                        }
                    }
                }
            }
            TextButton(onClick = {
                editing = EndpointProfile(
                    UUID.randomUUID().toString(),
                    "Z.ai",
                    "https://api.z.ai/api/paas/v4",
                    paramProfile = ParamProfile.STRICT,
                )
                newKey = ""
            }) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text("Add endpoint")
            }

            Spacer(Modifier.height(24.dp))
            Text("Models", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            state.models.forEach { m ->
                Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Row(
                        Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(m.id, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                m.profileId,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        TextButton(onClick = { vm.setActiveModel(m.id) }) {
                            Text(if (state.activeModelId == m.id) "✓" else "Use")
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = newModelName,
                    onValueChange = { newModelName = it },
                    label = { Text("Model id (e.g. glm-5.4)") },
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Button(
                    enabled = newModelName.isNotBlank() && state.activeProfileId != null,
                    onClick = {
                        vm.addModel(
                            ModelEntry(newModelName, newModelName, state.activeProfileId!!)
                        )
                        newModelName = ""
                    },
                ) {
                    Text("Add")
                }
            }

            Spacer(Modifier.height(32.dp))
        }
    }

    editing?.let { p ->
        var name by remember(p.id) { mutableStateOf(p.name) }
        var url by remember(p.id) { mutableStateOf(p.baseUrl) }
        var strict by remember(p.id) { mutableStateOf(p.paramProfile == ParamProfile.STRICT) }

        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text("Edit endpoint") },
            text = {
                Column {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Name") },
                        singleLine = true,
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = url,
                        onValueChange = { url = it },
                        label = { Text("Base URL") },
                        singleLine = true,
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = newKey,
                        onValueChange = { newKey = it },
                        label = { Text("API key (leave blank to keep)") },
                        singleLine = true,
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = strict, onCheckedChange = { strict = it })
                        Text("Strict (drop unsupported params)")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val updated = p.copy(
                        name = name,
                        baseUrl = url,
                        paramProfile = if (strict) ParamProfile.STRICT else ParamProfile.PERMISSIVE,
                    )
                    vm.upsertProfile(updated, if (newKey.isNotBlank()) newKey else "")
                    editing = null
                }) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { editing = null }) {
                    Text("Cancel")
                }
            },
        )
    }
}
