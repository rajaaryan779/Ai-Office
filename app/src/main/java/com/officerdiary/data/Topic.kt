package com.officerdiary.data

data class TopicPdf(
    val file: String,
    val name: String,
    val sizeKb: Int,
)

data class Topic(
    val id: String,
    val folder: String,
    val labelMr: String,
    val labelEn: String,
    val pdfs: List<TopicPdf>,
) {
    val pdfCount: Int get() = pdfs.size
}

data class TopicIndex(
    val generatedAt: String,
    val topicCount: Int,
    val pdfCount: Int,
    val topics: List<Topic>,
)
