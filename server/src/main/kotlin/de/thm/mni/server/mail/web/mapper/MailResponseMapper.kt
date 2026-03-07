package de.thm.mni.server.mail.web.mapper

import de.thm.mni.server.attachment.persistence.AttachmentMetaProjection
import de.thm.mni.server.attachment.web.dto.AttachmentResponse
import de.thm.mni.server.mail.persistence.Mail
import de.thm.mni.server.mail.web.dto.MailRecipientDto
import de.thm.mni.server.mail.web.dto.MailResponse
import org.springframework.stereotype.Component

@Component
class MailResponseMapper {

    fun toResponse(
        mail: Mail,
        attachments: List<AttachmentMetaProjection> = emptyList()
    ): MailResponse {
        val mailId = mail.id ?: error("Mail.id is null (not persisted yet)")
        val ownerId = mail.owner.id ?: error("Owner.id is null (not persisted yet)")

        return MailResponse(
            id = mailId,
            ownerId = ownerId,
            ownerEmail = mail.owner.email,
            fromAddress = mail.metaData?.fromAddress,
            subject = mail.subject,
            content = mail.content,
            recipients = mail.recipients.map { MailRecipientDto(it.address, it.type) },
            status = mail.metaData?.status,
            source = mail.metaData?.source,
            createdAt = mail.metaData?.createdAt,
            updatedAt = mail.metaData?.updatedAt,
            sentAt = mail.metaData?.sentAt,
            attachments = attachments.map { p ->
                AttachmentResponse(
                    id = p.id,
                    mailId = p.mailId,
                    fileName = p.fileName,
                    mediaType = p.mediaType,
                    size = p.size
                )
            }
        )
    }
}