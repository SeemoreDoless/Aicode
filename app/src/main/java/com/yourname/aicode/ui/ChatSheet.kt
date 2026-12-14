package com.yourname.aicode.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.yourname.aicode.ai.ModelEntry
import com.yourname.aicode.workspace.ChatMsg

@Composable
fun ChatSheet(
    messages: List<ChatMsg>,
    streaming: Boolean,
    streamText: String,
    streamReasoning: String,
    reasoningDone: Boolean,
    models: List<ModelEntry>,
    activeModelId: String?,
    onModelChange: (String) -> Unit,
    onSend: (String) -> Unit,
    onStop: () -> Unit,
) {
    var input by remember { mutableStateOf("") }
    var modelMenu by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size, streamText, streamReasoning) {
        val target = messages.size + if (streaming) 1 else 0
        if (target > 0) {
            listState.animateScrollToItem((target - 1).coerceAtLeast(0))
        }
    }

    Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
        Column(Modifier.fillMaxWidth().heightIn(max = 380.dp)) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = { modelMenu = true }) {
                    Text(
                        activeModelId ?: "Pick model",
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
                DropdownMenu(expanded = modelMenu, onDismissRequest = { modelMenu = false }) {
                    models.forEach { m ->
                        DropdownMenuItem(
                            text = { Text(m.displayName) },
                            onClick = {
                                onModelChange(m.id)
                                modelMenu = false
                            },
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                if (streaming) {
                    Text(
                        "Streaming…",
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
            HorizontalDivider()

            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp),
            ) {
                items(messages) { msg ->
                    MessageRow(msg.role, msg.content, msg.reasoning, msg.reasoningDone)
                }
                if (streaming) {
                    item {
                        MessageRow(
                            "assistant",
                            streamText,
                            streamReasoning.takeIf { it.isNotBlank() },
                            reasoningDone,
                        )
                    }
                }
            }

            Row(
                Modifier.fillMaxWidth().padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text("Ask about the open file…") },
                    modifier = Modifier.weight(1f),
                    maxLines = 4,
                    shape = RoundedCornerShape(12.dp),
                )
                Spacer(Modifier.width(8.dp))
                Button(
                    enabled = streaming || input.isNotBlank(),
                    onClick = {
                        if (streaming) {
                            onStop()
                        } else {
                            onSend(input)
                            input = ""
                        }
                    },
                ) {
                    Text(if (streaming) "Stop" else "Send")
                }
            }
        }
    }
}

@Composable
private fun MessageRow(
    role: String,
    content: String,
    reasoning: String?,
    reasoningDone: Boolean,
) {
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text(
            role.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = if (role == "user") {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
        if (reasoning != null) {
            ReasoningBlock(reasoning, reasoningDone)
            Spacer(Modifier.height(4.dp))
        }
        if (content.isNotBlank()) {
            Text(
                content,
                style = MaterialTheme.typography.bodyMedium,
                fontFamily = FontFamily.Monospace,
            )
        }
    }
}
