package com.yourname.aicode.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp

@Composable
fun ReasoningBlock(reasoning: String, done: Boolean) {
    var expanded by remember { mutableStateOf(false) }
    val amber = Color(0xFFC9A227)
    Column(
        Modifier
            .fillMaxWidth()
            .background(Color(0x14C9A227), RoundedCornerShape(10.dp))
            .clickable { expanded = !expanded }
            .padding(10.dp)
            .animateContentSize()
    ) {
        Text(
            if (done) (if (expanded) "▾ Thought" else "▸ Thought") else "▸ Thinking…",
            color = amber,
            style = MaterialTheme.typography.labelSmall,
        )
        if (expanded || !done) {
            Spacer(Modifier.height(4.dp))
            Text(
                reasoning,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
