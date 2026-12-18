package com.yourname.aicode.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun EmptyWorkspace(
    hasEndpoint: Boolean,
    hasModel: Boolean,
    activeEndpointName: String?,
    activeModelName: String?,
    onOpenFolder: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPalette: () -> Unit,
) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Tokens.Bg)
            .padding(Tokens.S4),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.widthIn(max = 360.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Tokens.S3),
        ) {
            Box(
                Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Tokens.AccentDim),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "</>",
                    color = Tokens.AccentBright,
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                )
            }
            Text(
                "No file open",
                style = MaterialTheme.typography.titleMedium,
                color = Tokens.TextPrimary,
            )
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(Tokens.R1))
                    .background(Tokens.Surface)
                    .border(1.dp, Tokens.Border, RoundedCornerShape(Tokens.R1))
                    .padding(Tokens.S3),
                verticalArrangement = Arrangement.spacedBy(Tokens.S2),
            ) {
                StatusLine(
                    ok = hasEndpoint,
                    label = if (hasEndpoint) "Endpoint: ${activeEndpointName.orEmpty()}" else "Endpoint: not configured",
                )
                StatusLine(
                    ok = hasModel,
                    label = if (hasModel) "Model: ${activeModelName.orEmpty()}" else "Model: not configured",
                )
            }
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Tokens.S2),
            ) {
                Button(
                    onClick = onOpenFolder,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Tokens.Accent,
                        contentColor = Color.Black,
                    ),
                ) {
                    Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(Tokens.S1))
                    Text("Open folder")
                }
                OutlinedButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(Tokens.S1))
                    Text("Settings")
                }
            }
            OutlinedButton(
                onClick = onOpenPalette,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(Tokens.S1))
                Text("Command palette")
            }
        }
    }
}

@Composable
private fun StatusLine(ok: Boolean, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(if (ok) Tokens.Success else Tokens.Reasoning)
        )
        Spacer(Modifier.width(Tokens.S2))
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = if (ok) Tokens.TextSecondary else Tokens.TextMuted,
            fontFamily = FontFamily.Monospace,
        )
    }
}
