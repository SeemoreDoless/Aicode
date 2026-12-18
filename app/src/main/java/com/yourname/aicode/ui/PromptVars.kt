package com.yourname.aicode.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.yourname.aicode.workspace.PromptTemplate

private val VAR = Regex("\\{\\{\\s*(\\w+)\\s*\\}\\}")

fun extractVars(body: String): List<String> =
    VAR.findAll(body).map { it.groupValues[1] }.distinct().toList()

fun fillTemplate(body: String, values: Map<String, String>): String =
    VAR.replace(body) { values[it.groupValues[1]] ?: it.value }

@Composable
fun PromptVariableDialog(
    template: PromptTemplate,
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit,
) {
    val vars = remember(template.id) { extractVars(template.body) }
    val values = remember(template.id) {
        mutableStateMapOf<String, String>().apply { vars.forEach { put(it, "") } }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(template.title) },
        text = {
            Column {
                vars.forEach { v ->
                    OutlinedTextField(
                        value = values[v].orEmpty(),
                        onValueChange = { values[v] = it },
                        label = { Text(v) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )
                    Spacer(Modifier.height(8.dp))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSubmit(fillTemplate(template.body, values)) }) { Text("Insert") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
