package com.yourname.aicode.ui

import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.yourname.aicode.ai.ModelEntry
import com.yourname.aicode.workspace.ChatMsg
import com.yourname.aicode.workspace.EditorTab
import com.yourname.aicode.workspace.PromptTemplate

private sealed interface Segment {
    data class Text(val s: String) : Segment
    data class Code(val lang: String, val code: String, val complete: Boolean) : Segment
}

private fun parseSegments(text: String): List<Segment> {
    val result = mutableListOf<Segment>()
    var cursor = 0
    val fence = Regex("```(\\w*)")
    while (cursor < text.length) {
        val m = fence.find(text, cursor) ?: break
        if (m.range.first > cursor) result += Segment.Text(text.substring(cursor, m.range.first))
        val lang = m.groupValues[1].ifBlank { "code" }
        val codeStart = m.range.last + 1
        val close = text.indexOf("```", codeStart)
        if (close < 0) {
            result += Segment.Code(lang, text.substring(codeStart).trimStart('\n'), false)
            cursor = text.length
        } else {
            result += Segment.Code(lang, text.substring(codeStart, close).trimStart('\n'), true)
            cursor = close + 3
        }
    }
    if (cursor < text.length) result += Segment.Text(text.substring(cursor))
    return result
}

private fun estimateTokens(
    messages: List<ChatMsg>,
    tab: EditorTab?,
    streamText: String,
    streamReasoning: String,
): Int {
    var chars = streamText.length + streamReasoning.length
    messages.forEach { chars += it.content.length + (it.reasoning?.length ?: 0) }
    if (tab != null) chars += tab.content.length
    return chars / 4 + 1
}

private fun fmtTokens(n: Int): String =
    if (n >= 1000) "%.1fk".format(n / 1000f) else n.toString()

@Composable
fun ChatSheet(
    modifier: Modifier = Modifier,
    messages: List<ChatMsg>,
    streaming: Boolean,
    streamText: String,
    streamReasoning: String,
    streamStatus: String?,
    reasoningDone: Boolean,
    models: List<ModelEntry>,
    activeModelId: String?,
    activeTab: EditorTab?,
    prompts: List<PromptTemplate>,
    contextWindow: Int,
    onModelChange: (String) -> Unit,
    onSend: (String) -> Unit,
    onStop: () -> Unit,
    onEditUser: (Int, String) -> Unit,
    onRegenerate: () -> Unit,
) {
    var input by remember { mutableStateOf("") }
    var modelMenu by remember { mutableStateOf(false) }
    var editingIndex by remember { mutableStateOf<Int?>(null) }
    var editingText by remember { mutableStateOf("") }
    var pendingTemplate by remember { mutableStateOf<PromptTemplate?>(null) }
    var previewArtifact by remember { mutableStateOf<Pair<String, String>?>(null) }

    val listState = rememberLazyListState()
    val haptics = rememberHaptics()

    val voiceLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { res ->
        val spoken = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (!spoken.isNullOrBlank()) {
            input = (input + " " + spoken).trim()
        }
    }

    LaunchedEffect(messages.size, streamText, streamReasoning) {
        val target = messages.size + if (streaming) 1 else 0
        if (target > 0) listState.animateScrollToItem((target - 1).coerceAtLeast(0))
    }

    val slashQuery = if (input.startsWith("/") && !input.contains('\n')) input.drop(1) else null
    val filteredPrompts = prompts.filter { p ->
        slashQuery.isNullOrBlank() ||
            p.title.lowercase().contains(slashQuery.lowercase()) ||
            p.body.lowercase().contains(slashQuery.lowercase())
    }

    Column(modifier.background(Tokens.Surface)) {
        Row(
            Modifier.fillMaxWidth().background(Tokens.Surface)
                .padding(horizontal = Tokens.S3, vertical = Tokens.S2),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.clip(RoundedCornerShape(Tokens.R1))
                    .background(Tokens.SurfaceElevated)
                    .border(1.dp, Tokens.Border, RoundedCornerShape(Tokens.R1))
                    .clickable { modelMenu = true }
                    .padding(horizontal = Tokens.S3, vertical = 6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(7.dp).clip(CircleShape).background(Tokens.Accent2))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        activeModelId ?: "Pick model",
                        style = MaterialTheme.typography.labelMedium,
                        color = Tokens.TextPrimary,
                        fontFamily = FontFamily.Monospace,
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.Default.KeyboardArrowDown, null, tint = Tokens.TextMuted, modifier = Modifier.size(16.dp))
                }
            }
            DropdownMenu(expanded = modelMenu, onDismissRequest = { modelMenu = false }) {
                if (models.isEmpty()) {
                    DropdownMenuItem(text = { Text("No models — add in Settings") }, onClick = { modelMenu = false })
                } else {
                    models.forEach { m ->
                        DropdownMenuItem(
                            text = { Text(m.displayName, fontFamily = FontFamily.Monospace) },
                            onClick = { onModelChange(m.id); modelMenu = false },
                        )
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            if (streaming) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(7.dp).clip(CircleShape).background(Tokens.Accent2))
                    Spacer(Modifier.width(6.dp))
                    Text("Streaming", color = Tokens.Accent2, style = MaterialTheme.typography.labelSmall)
                }
            } else {
                Text("AI", color = Tokens.TextMuted, style = MaterialTheme.typography.labelSmall)
            }
        }
        HorizontalDivider(color = Tokens.Border)

        if (messages.isEmpty() && !streaming) {
            Column(
                Modifier.weight(1f).fillMaxWidth().padding(Tokens.S4),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(Tokens.AccentDim),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Default.AutoAwesome, null, tint = Tokens.AccentBright, modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.height(Tokens.S3))
                Text("Ready to build", style = MaterialTheme.typography.titleMedium, color = Tokens.TextPrimary)
                Spacer(Modifier.height(Tokens.S1))
                Text(
                    if (activeTab != null) "Open file: ${activeTab.name}" else "Open a file or ask anything",
                    style = MaterialTheme.typography.bodySmall,
                    color = Tokens.TextMuted,
                )
                Spacer(Modifier.height(Tokens.S4))
                val chips = listOf(
                    "Explain the open file",
                    "Find a bug in this code",
                    "Refactor for readability",
                    "Write unit tests",
                )
                Column(verticalArrangement = Arrangement.spacedBy(Tokens.S2), modifier = Modifier.fillMaxWidth()) {
                    chips.forEach { chip ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(Tokens.R1))
                                .background(Tokens.SurfaceCard)
                                .border(1.dp, Tokens.Border, RoundedCornerShape(Tokens.R1))
                                .clickable { haptics.tick(); onSend(chip) }
                                .padding(horizontal = Tokens.S3, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(chip, style = MaterialTheme.typography.bodySmall, color = Tokens.TextSecondary, modifier = Modifier.weight(1f))
                            Icon(Icons.Default.ArrowForward, null, tint = Tokens.Accent, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = Tokens.S3),
                verticalArrangement = Arrangement.spacedBy(Tokens.S1),
            ) {
                itemsIndexed(messages, key = { _, msg -> msg.id }) { index, msg ->
                    val isLastAssistant = msg.role == "assistant" && index == messages.lastIndex && !streaming
                    MessageRow(
                        role = msg.role,
                        content = msg.content,
                        reasoning = msg.reasoning,
                        reasoningDone = msg.reasoningDone,
                        streaming = false,
                        status = null,
                        canEdit = msg.role == "user",
                        onEdit = {
                            editingIndex = index
                            editingText = msg.content
                        },
                        canRegenerate = isLastAssistant,
                        onRegenerate = onRegenerate,
                        onPreviewArtifact = { lang, code -> previewArtifact = lang to code },
                    )
                }
                if (streaming) {
                    item {
                        MessageRow(
                            role = "assistant",
                            content = streamText,
                            reasoning = streamReasoning.takeIf { it.isNotBlank() },
                            reasoningDone = reasoningDone,
                            streaming = true,
                            status = streamStatus,
                            onPreviewArtifact = { lang, code -> previewArtifact = lang to code },
                        )
                    }
                }
            }
        }

        val est = estimateTokens(messages, activeTab, streamText, streamReasoning)
        val pct = if (contextWindow > 0) est.toFloat() / contextWindow else 0f
        val meterColor = when {
            pct > 0.8f -> Tokens.Danger
            pct > 0.5f -> Tokens.Reasoning
            else -> Tokens.TextMuted
        }
        if (activeTab != null || messages.isNotEmpty()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = Tokens.S3, vertical = Tokens.S1),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (activeTab != null) {
                    Surface(color = Tokens.SurfaceElevated, shape = RoundedCornerShape(Tokens.R1)) {
                        Row(
                            Modifier.border(1.dp, Tokens.Border, RoundedCornerShape(Tokens.R1))
                                .padding(horizontal = Tokens.S2, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(Modifier.size(6.dp).clip(CircleShape).background(Tokens.Success))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                activeTab.name,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = Tokens.TextSecondary,
                            )
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
                Text(
                    "~${fmtTokens(est)} / ${fmtTokens(contextWindow)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = meterColor,
                )
            }
        }

        Box(Modifier.fillMaxWidth()) {
            DropdownMenu(
                expanded = slashQuery != null && filteredPrompts.isNotEmpty(),
                onDismissRequest = { if (input.startsWith("/")) input = "" },
            ) {
                filteredPrompts.forEach { p ->
                    DropdownMenuItem(
                        text = { Text(p.title) },
                        onClick = {
                            input = ""
                            if (extractVars(p.body).isEmpty()) {
                                input = p.body
                            } else {
                                pendingTemplate = p
                            }
                        },
                    )
                }
            }
            Row(
                Modifier.fillMaxWidth().background(Tokens.Surface)
                    .padding(Tokens.S2).animateContentSize(tween(Tokens.FadeMs)),
                verticalAlignment = Alignment.Bottom,
            ) {
                IconButton(
                    onClick = {
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(
                                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                            )
                        }
                        runCatching { voiceLauncher.launch(intent) }
                    },
                    modifier = Modifier.size(44.dp),
                ) {
                    Icon(Icons.Default.Mic, contentDescription = "Voice", tint = Tokens.TextMuted)
                }
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text("Ask…  (/ for prompts)", color = Tokens.TextMuted) },
                    modifier = Modifier.weight(1f),
                    maxLines = 6,
                    minLines = 1,
                    shape = RoundedCornerShape(Tokens.R2),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Tokens.Accent,
                        unfocusedBorderColor = Tokens.BorderBright,
                        focusedContainerColor = Tokens.SurfaceElevated,
                        unfocusedContainerColor = Tokens.SurfaceElevated,
                        cursorColor = Tokens.Accent,
                        focusedTextColor = Tokens.TextPrimary,
                        unfocusedTextColor = Tokens.TextPrimary,
                    ),
                )
                Spacer(Modifier.width(Tokens.S2))
                Button(
                    enabled = streaming || input.isNotBlank(),
                    onClick = {
                        haptics.medium()
                        if (streaming) onStop() else {
                            onSend(input)
                            input = ""
                        }
                    },
                    shape = RoundedCornerShape(Tokens.R2),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (streaming) Tokens.Danger else Tokens.Accent,
                        contentColor = if (streaming) Tokens.TextPrimary else Color.Black,
                        disabledContainerColor = Tokens.SurfaceElevated,
                        disabledContentColor = Tokens.TextMuted,
                    ),
                    modifier = Modifier.height(52.dp),
                ) {
                    Text(if (streaming) "Stop" else "Send", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    editingIndex?.let { idx ->
        AlertDialog(
            onDismissRequest = { editingIndex = null },
            title = { Text("Edit message") },
            text = {
                OutlinedTextField(
                    value = editingText,
                    onValueChange = { editingText = it },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 8,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val idxCopy = idx
                    editingIndex = null
                    onEditUser(idxCopy, editingText)
                }) { Text("Send") }
            },
            dismissButton = { TextButton(onClick = { editingIndex = null }) { Text("Cancel") } },
        )
    }

    pendingTemplate?.let { tpl ->
        PromptVariableDialog(
            template = tpl,
            onDismiss = { pendingTemplate = null },
            onSubmit = { filled ->
                input = filled
                pendingTemplate = null
            },
        )
    }

    previewArtifact?.let { (lang, code) ->
        ArtifactPreviewDialog(lang, code) { previewArtifact = null }
    }
}

@Composable
private fun MessageRow(
    role: String,
    content: String,
    reasoning: String?,
    reasoningDone: Boolean,
    streaming: Boolean,
    status: String? = null,
    canEdit: Boolean = false,
    onEdit: (() -> Unit)? = null,
    canRegenerate: Boolean = false,
    onRegenerate: (() -> Unit)? = null,
    onPreviewArtifact: ((String, String) -> Unit)? = null,
) {
    Column(Modifier.fillMaxWidth().padding(vertical = Tokens.S2)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                role.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = if (role == "user") Tokens.AccentBright else Tokens.TextMuted,
            )
            Spacer(Modifier.weight(1f))
            if (canEdit && onEdit != null) {
                TextButton(onClick = onEdit, contentPadding = PaddingValues(horizontal = 6.dp)) {
                    Text("Edit", style = MaterialTheme.typography.labelSmall, color = Tokens.TextMuted)
                }
            }
            if (canRegenerate && onRegenerate != null) {
                TextButton(onClick = onRegenerate, contentPadding = PaddingValues(horizontal = 6.dp)) {
                    Text("Regenerate", style = MaterialTheme.typography.labelSmall, color = Tokens.Accent)
                }
            }
        }
        Spacer(Modifier.height(Tokens.S1))
        if (streaming && !status.isNullOrBlank()) {
            Row(Modifier.padding(bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(Tokens.Accent2))
                Spacer(Modifier.width(6.dp))
                Text(status, style = MaterialTheme.typography.labelSmall, color = Tokens.Accent2)
            }
        }
        if (reasoning != null) {
            ReasoningBlock(reasoning, reasoningDone)
            Spacer(Modifier.height(Tokens.S2))
        }
        if (content.isNotBlank()) {
            parseSegments(content).forEach { seg ->
                when (seg) {
                    is Segment.Text -> MarkdownText(seg.s)
                    is Segment.Code -> CodeCard(seg.lang, seg.code, seg.complete, onPreviewArtifact)
                }
                Spacer(Modifier.height(2.dp))
            }
            if (streaming) StreamingCaret()
        }
    }
}

@Composable
private fun CodeCard(
    lang: String,
    code: String,
    complete: Boolean,
    onPreview: ((String, String) -> Unit)?,
) {
    val canPreview = complete && lang.lowercase() in setOf("html", "htm", "svg")
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(Tokens.R1))
            .background(Tokens.SurfaceCard)
            .border(1.dp, Tokens.Border, RoundedCornerShape(Tokens.R1))
    ) {
        Row(
            Modifier.fillMaxWidth().background(Tokens.Surface)
                .padding(horizontal = Tokens.S2, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                lang,
                style = MaterialTheme.typography.labelSmall,
                color = Tokens.AccentBright,
                fontFamily = FontFamily.Monospace,
            )
            Spacer(Modifier.weight(1f))
            if (!complete) {
                Text("streaming…", style = MaterialTheme.typography.labelSmall, color = Tokens.Accent2)
            } else if (canPreview && onPreview != null) {
                TextButton(
                    onClick = { onPreview(lang, code) },
                    contentPadding = PaddingValues(horizontal = 6.dp),
                ) {
                    Text("Preview", style = MaterialTheme.typography.labelSmall, color = Tokens.Accent2)
                }
            }
        }
        Text(
            code,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = Tokens.MonoCode),
            fontFamily = FontFamily.Monospace,
            color = Tokens.TextPrimary,
            modifier = Modifier.padding(Tokens.S2 + 2.dp),
        )
    }
}

@Composable
private fun StreamingCaret() {
    val alpha by rememberInfiniteTransition(label = "caret").animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "caret-alpha",
    )
    Box(
        Modifier.padding(top = 2.dp).size(width = 8.dp, height = 14.dp)
            .background(Tokens.Accent2.copy(alpha = alpha))
    )
}
