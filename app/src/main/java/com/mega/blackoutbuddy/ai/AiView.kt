package com.mega.blackoutbuddy.ai

/** What the UI shows for the AI explanation of one match. The rule engine's trust always wins. */
sealed interface AiView {
    data object Pending : AiView
    data class Ok(
        val reason: String,
        val citedFields: List<String>,
        val warnings: List<String>,
        val needsPerson: Boolean,
    ) : AiView
    /** Show the rule-based reason with a small note, e.g. "AI offline". */
    data class Fallback(val note: String) : AiView
}
