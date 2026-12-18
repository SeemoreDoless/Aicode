package com.yourname.aicode.ui

import android.annotation.SuppressLint
import android.webkit.WebView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

private fun wrapArtifact(lang: String, code: String): String = when (lang.lowercase()) {
    "svg" -> """
        <html><body style="margin:0;background:#05070A;display:flex;align-items:center;justify-content:center;height:100vh">
        $code
        </body></html>
    """.trimIndent()
    "html", "htm" -> code
    else -> "<pre style='color:#E6EAF0;background:#0E1218;padding:12px;white-space:pre-wrap'>" +
        code.replace("<", "&lt;") + "</pre>"
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun ArtifactPreviewDialog(lang: String, code: String, onClose: () -> Unit) {
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(Modifier.fillMaxSize().background(Tokens.Bg)) {
            Row(
                Modifier.fillMaxWidth().background(Tokens.Surface)
                    .padding(horizontal = Tokens.S3, vertical = Tokens.S2),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Preview · $lang",
                    style = MaterialTheme.typography.labelMedium,
                    color = Tokens.TextSecondary,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onClose) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = Tokens.TextMuted)
                }
            }
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        setBackgroundColor(android.graphics.Color.parseColor("#05070A"))
                        loadDataWithBaseURL(null, wrapArtifact(lang, code), "text/html", "utf-8", null)
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}
