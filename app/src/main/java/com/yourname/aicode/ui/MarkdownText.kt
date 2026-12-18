package com.yourname.aicode.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val INLINE = Regex("(\\*\\*[^*]+\\*\\*|\\*[^*]+\\*|`[^`]+`)")

fun buildInlineMarkdown(text: String, codeColor: Color = Tokens.Accent2): AnnotatedString = buildAnnotatedString {
    var last = 0
    INLINE.findAll(text).forEach { m ->
        if (m.range.first > last) append(text.substring(last, m.range.first))
        val token = m.value
        when {
            token.startsWith("**") -> withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                append(token.drop(2).dropLast(2))
            }
            token.startsWith("*") -> withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                append(token.drop(1).dropLast(1))
            }
            token.startsWith("`") -> withStyle(SpanStyle(fontFamily = FontFamily.Monospace, color = codeColor)) {
                append(token.drop(1).dropLast(1))
            }
            else -> append(token)
        }
        last = m.range.last + 1
    }
    if (last < text.length) append(text.substring(last))
}

@Composable
fun MarkdownText(
    text: String,
    style: TextStyle = MaterialTheme.typography.bodyMedium,
    color: Color = Tokens.TextPrimary,
) {
    val baseSize = if (style.fontSize != TextUnit.Unspecified) style.fontSize else 14.sp
    val lines = text.split("\n")
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        lines.forEach { raw ->
            val line = raw.trimEnd()
            when {
                line.isBlank() -> Spacer(Modifier.height(6.dp))
                line.startsWith("### ") -> Text(
                    buildInlineMarkdown(line.removePrefix("### ")),
                    style = style.copy(fontWeight = FontWeight.SemiBold),
                    color = color,
                )
                line.startsWith("## ") -> Text(
                    buildInlineMarkdown(line.removePrefix("## ")),
                    style = style.copy(fontWeight = FontWeight.Bold, fontSize = baseSize * 1.1f),
                    color = color,
                )
                line.startsWith("# ") -> Text(
                    buildInlineMarkdown(line.removePrefix("# ")),
                    style = style.copy(fontWeight = FontWeight.Bold, fontSize = baseSize * 1.2f),
                    color = color,
                )
                line.startsWith("- ") || line.startsWith("* ") -> Row {
                    Text("•", style = style, color = Tokens.TextMuted)
                    Spacer(Modifier.width(6.dp))
                    Text(buildInlineMarkdown(line.drop(2)), style = style, color = color)
                }
                else -> Text(buildInlineMarkdown(line), style = style, color = color)
            }
        }
    }
}
