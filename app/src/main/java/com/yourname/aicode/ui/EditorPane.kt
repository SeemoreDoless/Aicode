package com.yourname.aicode.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun EditorPane(name: String, content: String, onChange: (String) -> Unit) {
    val vScroll = rememberScrollState()
    val hScroll = rememberScrollState()
    val lines = content.split("\n").size.coerceAtLeast(1)
    val codeStyle = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontSize = Tokens.MonoCode,
        lineHeight = 20.sp,
        color = Tokens.TextPrimary,
    )

    Column(Modifier.fillMaxSize().background(Tokens.Bg)) {
        Row(
            Modifier
                .fillMaxWidth()
                .background(Tokens.Surface)
                .padding(horizontal = Tokens.S3, vertical = 5.dp)
        ) {
            Text(
                name,
                style = MaterialTheme.typography.labelSmall,
                color = Tokens.TextMuted,
                fontFamily = FontFamily.Monospace,
            )
        }
        HorizontalDivider(color = Tokens.Border)
        Row(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Tokens.Bg)
                .verticalScroll(vScroll)
                .padding(vertical = 8.dp)
        ) {
            Column(Modifier.padding(horizontal = 6.dp).widthIn(min = 36.dp)) {
                for (i in 1..lines) {
                    Text(
                        "$i",
                        style = codeStyle.copy(color = Color(0xFF555B66)),
                    )
                }
            }
            BasicTextField(
                value = content,
                onValueChange = onChange,
                cursorBrush = SolidColor(Tokens.Accent),
                textStyle = codeStyle,
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(hScroll)
                    .padding(end = 12.dp),
            )
        }
    }
}
