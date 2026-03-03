package de.thm.mni.server.mail.web.dto

import java.util.UUID

data class CreateMailRequest(
    val ownerId: UUID,
    val subject: String,
    val content: String,
    val recipients: List<MailRecipientDto> = emptyList()
)