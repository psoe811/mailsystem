package de.thm.mni.server.mail.web.dto

import jakarta.validation.Valid

data class UpdateMailRequest(
    val subject: String?,
    val content: String?,
    @field:Valid
    val recipients: List<MailRecipientDto>?
)