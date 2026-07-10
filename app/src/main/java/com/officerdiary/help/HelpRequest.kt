package com.officerdiary.help

enum class HelpStatus { OPEN, IN_PROGRESS, RESOLVED }

enum class ContactMethod { WHATSAPP, PHONE, EMAIL }

data class HelpRequest(
    val id: String = "",
    val requesterUid: String = "",
    val requesterName: String = "",
    val requesterDeptId: String = "",
    val topic: String = "",
    val description: String = "",
    val contactMethod: ContactMethod = ContactMethod.WHATSAPP,
    val contactValue: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val status: HelpStatus = HelpStatus.OPEN,
    val helperUid: String = "",
    val helperName: String = "",
    val helperResponse: String = "",
)
