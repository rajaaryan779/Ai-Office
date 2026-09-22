package com.officerdiary.data

/**
 * Shared state between the AI assistant and the GR directory.
 *
 * [dept] narrows the assistant: with a department chosen, a question is matched against
 * only that department's GRs (a few thousand) instead of all ~१,६९,०००, which is the single
 * biggest accuracy win available — the directory is indexed in English while questions come
 * in Marathi, so the smaller the haystack, the better the match.
 *
 * [pendingAsk] is the one-shot hand-off for "या GR बद्दल विचारा": the directory stores the
 * GR, the chat screen consumes it once and answers from that GR's own text.
 */
object GrScope {

    /** Department the assistant is currently restricted to; null = search everything. */
    @Volatile
    var dept: GrDept? = null

    /** A GR the user asked about from the directory. */
    @Volatile
    var pendingAsk: GrItem? = null

    /** Read-and-clear, so the question fires exactly once. */
    fun consumeAsk(): GrItem? {
        val g = pendingAsk
        pendingAsk = null
        return g
    }
}
