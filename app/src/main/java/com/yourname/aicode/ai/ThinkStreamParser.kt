package com.yourname.aicode.ai

class ThinkStreamParser {
    private val buf = StringBuilder()
    private var inThink = false
    private val OPEN = "<think>"
    private val CLOSE = "</think>"
    private val maxTag = maxOf(OPEN.length, CLOSE.length)

    fun feed(delta: String): List<AiChunk> = buildList {
        buf.append(delta)
        while (true) {
            val tag = if (inThink) CLOSE else OPEN
            val idx = buf.indexOf(tag)
            if (idx >= 0) {
                val before = buf.substring(0, idx)
                if (before.isNotEmpty()) {
                    add(if (inThink) AiChunk.Reasoning(before) else AiChunk.Text(before))
                }
                buf.delete(0, idx + tag.length)
                inThink = !inThink
                if (!inThink) add(AiChunk.ReasoningDone)
            } else {
                val safe = (buf.length - maxTag + 1).coerceAtLeast(0)
                if (safe > 0) {
                    val out = buf.substring(0, safe)
                    add(if (inThink) AiChunk.Reasoning(out) else AiChunk.Text(out))
                    buf.delete(0, safe)
                }
                break
            }
        }
    }

    fun flush(): List<AiChunk> = buildList {
        if (buf.isNotEmpty()) {
            add(if (inThink) AiChunk.Reasoning(buf.toString()) else AiChunk.Text(buf.toString()))
        }
        if (inThink) add(AiChunk.ReasoningDone)
        buf.clear()
    }
}
