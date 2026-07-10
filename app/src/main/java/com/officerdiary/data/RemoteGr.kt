package com.officerdiary.data

data class RemoteGr(
    val id: String = "",
    val name: String = "",
    val filename: String = "",
    val storagePath: String = "",   // used as local cache key
    val downloadUrl: String = "",   // direct R2 HTTPS URL
    val sizeKb: Int = 0,
    val keywords: String = "",
    val hasText: Boolean = false,   // true if an extracted .txt sidecar exists in R2
) {
    fun toTopicPdf() = TopicPdf(
        file = storagePath,
        name = name,
        sizeKb = sizeKb,
    )
}
