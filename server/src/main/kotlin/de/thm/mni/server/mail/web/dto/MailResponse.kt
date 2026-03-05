package de.thm.mni.server.mail.web.dto

import de.thm.mni.server.attachment.web.dto.AttachmentResponse
import de.thm.mni.server.mail.persistence.MailSource
import de.thm.mni.server.mail.persistence.MailStatus
import java.time.LocalDateTime
import java.util.UUID

data class MailResponse(
    val id: UUID,
    val ownerId: UUID,
    val ownerEmail: String,
    val fromAddress: String?,
    val subject: String,
    val content: String,
    val recipients: List<MailRecipientDto>,
    val status: MailStatus?,
    val source: MailSource?,
    val createdAt: LocalDateTime?,
    val updatedAt: LocalDateTime?,
    val sentAt: LocalDateTime?,
    val attachments: List<AttachmentResponse> = emptyList()
)