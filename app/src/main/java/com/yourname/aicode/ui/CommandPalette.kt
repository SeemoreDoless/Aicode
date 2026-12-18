package com.yourname.aicode.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ListItem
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.yourname.aicode.ai.ModelEntry
import com.yourname.aicode.workspace.EditorTab

@Composable
fun CommandPalette(
    tabs: List<EditorTab>,
    models: List<ModelEntry>,
    onFile: (String) -> Unit,
    onModel: (String) -> Unit,
    onClose: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    Box(Modifier.fillMaxSize().background(Color(0x99000000))) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            shape = MaterialTheme.shapes.large,
            color = Tokens.Surface,
        ) {
            Column(Modifier.padding(12.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Search files or models") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                LazyColumn(Modifier.heightIn(max = 400.dp)) {
                    val q = query.lowercase()
                    items(tabs.filter { q.isBlank() || it.name.lowercase().contains(q) }) { t ->
                        ListItem(
                            headlineContent = { Text(t.name) },
                            supportingContent = { Text("file") },
                            modifier = Modifier.clickable { onFile(t.uri) },
                        )
                    }
                    items(models.filter { q.isBlank() || it.displayName.lowercase().contains(q) }) { m ->
                        ListItem(
                            headlineContent = { Text(m.displayName) },
                            supportingContent = { Text("model · ${m.profileId}") },
                            modifier = Modifier.clickable { onModel(m.id) },
                        )
                    }
                }
                TextButton(
                    onClick = onClose,
                    modifier = Modifier.align(Alignment.End),
                ) {
                    Text("Close")
                }
            }
        }
    }
}
