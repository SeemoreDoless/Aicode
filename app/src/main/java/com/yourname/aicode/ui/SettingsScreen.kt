package com.yourname.aicode.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yourname.aicode.ai.EndpointKind
import com.yourname.aicode.ai.EndpointProfile
import com.yourname.aicode.ai.ModelEntry
import com.yourname.aicode.ai.ParamProfile
import com.yourname.aicode.viewmodel.AppViewModel
import java.util.UUID

private data class Preset(
    val name: String,
    val url: String,
    val kind: EndpointKind = EndpointKind.GENERAL,
    val ctx: Int = 8192,
)

private val PRESETS = listOf(
    Preset("Z.ai", "https://api.z.ai/api/paas/v4", EndpointKind.GENERAL, 128000),
    Preset("OpenAI", "https://api.openai.com/v1", EndpointKind.GENERAL, 128000),
    Preset("DeepSeek", "https://api.deepseek.com/v1", EndpointKind.GENERAL, 64000),
    Preset("Local Ollama", "http://127.0.0.1:11434/v1", EndpointKind.LOCAL, 4096),
    Preset("Custom", "", EndpointKind.GENERAL, 8192),
)

@Composable
fun SettingsScreen(vm: AppViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    var editing: EndpointProfile? by remember { mutableStateOf(null) }
    var newModelName by remember { mutableStateOf("") }
    var presetMenu by remember { mutableStateOf(false) }

    Surface(Modifier.fillMaxSize(), color = Tokens.Bg) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Tokens.S4)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Settings", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                IconButton(onClick = { vm.showSettings(false) }) {
                    Icon(Icons.Default.Close, contentDescription = null, tint = Tokens.TextMuted)
                }
            }
            Spacer(Modifier.height(Tokens.S5))

            Text("Endpoints", style = MaterialTheme.typography.titleMedium, color = Tokens.TextPrimary)
            Spacer(Modifier.height(Tokens.S2))
            state.profiles.forEach { p ->
                EndpointCard(
                    profile = p,
                    isActive = state.activeProfileId == p.id,
                    onActivate = { vm.setActiveProfile(p.id) },
                    onEdit = { editing = p },
                    onDelete = { vm.deleteProfile(p.id) },
                )
            }
            Box {
                TextButton(onClick = { presetMenu = true }) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(Tokens.S1))
                    Text("Add endpoint")
                }
                DropdownMenu(expanded = presetMenu, onDismissRequest = { presetMenu = false }) {
                    PRESETS.forEach { pr ->
                        DropdownMenuItem(
                            text = { Text(pr.name) },
                            onClick = {
                                editing = EndpointProfile(
                                    id = UUID.randomUUID().toString(),
                                    name = pr.name,
                                    baseUrl = pr.url,
                                    kind = pr.kind,
                                    paramProfile = ParamProfile.STRICT,
                                    contextWindow = pr.ctx,
                                )
                                presetMenu = false
                            },
                        )
                    }
                }
            }

            Spacer(Modifier.height(Tokens.S5))
            Text("Models", style = MaterialTheme.typography.titleMedium, color = Tokens.TextPrimary)
            Spacer(Modifier.height(Tokens.S2))
            state.models.forEach { m ->
                Card(
                    Modifier.fillMaxWidth().padding(vertical = Tokens.S1)
                        .border(1.dp, Tokens.Border, MaterialTheme.shapes.medium),
                    colors = CardDefaults.cardColors(containerColor = Tokens.Surface),
                ) {
                    Row(Modifier.padding(Tokens.S3), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(m.id, style = MaterialTheme.typography.bodyMedium, fontFamily = FontFamily.Monospace)
                            Text(
                                m.profileId.take(8),
                                style = MaterialTheme.typography.labelSmall,
                                color = Tokens.TextMuted,
                                fontFamily = FontFamily.Monospace,
                            )
                        }
                        TextButton(onClick = { vm.setActiveModel(m.id) }) {
                            Text(if (state.activeModelId == m.id) "✓ active" else "Use", color = Tokens.Accent)
                        }
                    }
                }
            }
            Spacer(Modifier.height(Tokens.S2))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = newModelName,
                    onValueChange = { newModelName = it },
                    label = { Text("Model id (e.g. glm-5.4)") },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                )
                Spacer(Modifier.width(Tokens.S2))
                Button(
                    enabled = newModelName.isNotBlank() && state.activeProfileId != null,
                    onClick = {
                        vm.addModel(ModelEntry(newModelName, newModelName, state.activeProfileId!!))
                        newModelName = ""
                    },
                ) { Text("Add") }
            }

            Spacer(Modifier.height(Tokens.S5))
            Text("Prompt templates", style = MaterialTheme.typography.titleMedium, color = Tokens.TextPrimary)
            Spacer(Modifier.height(Tokens.S2))
            state.prompts.forEach { p ->
                Card(
                    Modifier.fillMaxWidth().padding(vertical = 3.dp)
                        .border(1.dp, Tokens.Border, MaterialTheme.shapes.medium),
                    colors = CardDefaults.cardColors(containerColor = Tokens.Surface),
                ) {
                    Column(Modifier.padding(Tokens.S3)) {
                        Text(p.title, style = MaterialTheme.typography.titleSmall, color = Tokens.TextPrimary)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            p.body.replace("\n", " ").take(80),
                            style = MaterialTheme.typography.labelSmall,
                            color = Tokens.TextMuted,
                            fontFamily = FontFamily.Monospace,
                        )
                    }
                }
            }

            Spacer(Modifier.height(Tokens.S5))
        }
    }

    editing?.let { p ->
        var name by remember(p.id) { mutableStateOf(p.name) }
        var url by remember(p.id) { mutableStateOf(p.baseUrl) }
        var keyInput by remember(p.id) { mutableStateOf("") }
        var strict by remember(p.id) { mutableStateOf(p.paramProfile == ParamProfile.STRICT) }
        var ctx by remember(p.id) { mutableStateOf(p.contextWindow.toString()) }

        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text("Edit endpoint") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    OutlinedTextField(name, { name = it }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(Tokens.S2))
                    OutlinedTextField(url, { url = it }, label = { Text("Base URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(Tokens.S2))
                    OutlinedTextField(
                        value = keyInput,
                        onValueChange = { keyInput = it },
                        label = { Text(if (p.kind == EndpointKind.LOCAL) "API key (optional for local)" else "API key (leave blank to keep)") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(Tokens.S2))
                    OutlinedTextField(
                        value = ctx,
                        onValueChange = { new -> ctx = new.filter { it.isDigit() } },
                        label = { Text("Context window (tokens)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(Tokens.S2))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = strict, onCheckedChange = { strict = it })
                        Text("Strict (drop unsupported params)")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.upsertProfile(
                        p.copy(
                            name = name,
                            baseUrl = url,
                            paramProfile = if (strict) ParamProfile.STRICT else ParamProfile.PERMISSIVE,
                            contextWindow = ctx.toIntOrNull() ?: p.contextWindow,
                        ),
                        keyInput,
                    )
                    editing = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun EndpointCard(
    profile: EndpointProfile,
    isActive: Boolean,
    onActivate: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(
        Modifier.fillMaxWidth().padding(vertical = Tokens.S1)
            .border(1.dp, if (isActive) Tokens.Accent else Tokens.Border, MaterialTheme.shapes.medium),
        colors = CardDefaults.cardColors(containerColor = Tokens.Surface),
    ) {
        Column(Modifier.padding(Tokens.S3)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(profile.name, style = MaterialTheme.typography.titleSmall, color = Tokens.TextPrimary)
                if (isActive) {
                    Spacer(Modifier.width(Tokens.S2))
                    Surface(color = Tokens.Accent.copy(alpha = 0.15f), shape = MaterialTheme.shapes.small) {
                        Text(
                            "ACTIVE",
                            style = MaterialTheme.typography.labelSmall,
                            color = Tokens.Accent,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.height(Tokens.S1))
            Text(
                profile.baseUrl,
                style = MaterialTheme.typography.labelSmall,
                color = Tokens.TextMuted,
                fontFamily = FontFamily.Monospace,
            )
            Text(
                "ctx ${profile.contextWindow} · ${profile.kind.name}",
                style = MaterialTheme.typography.labelSmall,
                color = Tokens.TextMuted,
            )
            Spacer(Modifier.height(Tokens.S2))
            Row {
                if (!isActive) TextButton(onClick = onActivate) { Text("Set active") }
                TextButton(onClick = onEdit) { Text("Edit") }
                TextButton(onClick = onDelete) { Text("Delete", color = Tokens.Danger) }
            }
        }
    }
}
