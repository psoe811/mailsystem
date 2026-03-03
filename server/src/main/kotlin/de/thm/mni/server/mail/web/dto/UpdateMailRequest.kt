package de.thm.mni.server.mail.web.dto

data class UpdateMailRequest(
    val subject: String?,
    val content: String?,
    val recipients: List<MailRecipientDto>?
)