package de.thm.mni.server.mail.web.dto

data class MailListResponse(
    val items: List<MailResponse>,
    val page: Int,
    val size: Int,
    val totalItems: Long,
    val totalPages: Int
)