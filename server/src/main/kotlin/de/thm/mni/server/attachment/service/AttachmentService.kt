package de.thm.mni.server.attachment.service

import de.thm.mni.server.attachment.persistence.AttachmentMetaProjection
import de.thm.mni.server.attachment.persistence.Attachment
import de.thm.mni.server.attachment.persistence.AttachmentRepository
import de.thm.mni.server.mail.persistence.MailRepository
import de.thm.mni.server.mail.persistence.MailStatus
import org.springframework.stereotype.Service
import org.springframework.web.multipart.MultipartFile
import java.util.UUID

@Service
class AttachmentService(
    private val attachmentRepository: AttachmentRepository,
    private val mailRepository: MailRepository
) {

    fun uploadAttachment(mailId: UUID, file: MultipartFile): Attachment {

        val mail = mailRepository.findById(mailId).orElse(null)
            ?: throw IllegalArgumentException("Mail not found: $mailId")

        if (mail.metaData?.status == MailStatus.SENT) {
            throw IllegalStateException("Sent mails are read-only")
        }

        if (file.isEmpty) {
            throw IllegalArgumentException("File must not be empty")
        }

        val attachment = Attachment(
            mediaType = file.contentType ?: "application/octet-stream",
            fileName = file.originalFilename ?: "file",
            size = file.bytes.size.toLong(),
            fileData = file.bytes,
            mail = mail
        )

        return attachmentRepository.save(attachment)
    }

    fun listAttachments(mailId: UUID): List<AttachmentMetaProjection> {
        if (!mailRepository.existsById(mailId)) {
            throw IllegalArgumentException("Mail not found: $mailId")
        }
        return attachmentRepository.findMetaByMailId(mailId)
    }

    fun getAttachment(id: UUID): Attachment {
        return attachmentRepository.findById(id).orElseThrow {
            IllegalArgumentException("Attachment not found: $id")
        }
    }

    fun deleteAttachment(id: UUID) {
        if (!attachmentRepository.existsById(id)) {
            throw IllegalArgumentException("Attachment not found: $id")
        }
        attachmentRepository.deleteById(id)
    }
}