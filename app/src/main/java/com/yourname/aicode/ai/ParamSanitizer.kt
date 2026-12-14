package com.yourname.aicode.ai

object ParamSanitizer {
    private val STRICT_DROP = setOf(
        "logit_bias",
        "frequency_penalty",
        "presence_penalty",
        "n",
        "seed",
        "stop",
        "response_format",
        "parallel_tool_calls"
    )

    fun sanitize(body: MutableMap<String, Any?>, profile: ParamProfile) {
        if (profile == ParamProfile.STRICT) {
            STRICT_DROP.forEach { body.remove(it) }
        }
        (body["temperature"] as? Double)?.let {
            body["temperature"] = it.coerceIn(0.0, 1.5)
        }
    }
}
