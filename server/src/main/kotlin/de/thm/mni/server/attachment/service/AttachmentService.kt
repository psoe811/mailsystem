package de.thm.mni.server.attachment.service

import de.thm.mni.server.auth.security.CurrentUser
import de.thm.mni.server.attachment.persistence.Attachment
import de.thm.mni.server.attachment.persistence.AttachmentMetaProjection
import de.thm.mni.server.attachment.persistence.AttachmentRepository
import de.thm.mni.server.mail.persistence.MailRepository
import de.thm.mni.server.mail.persistence.MailStatus
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.web.multipart.MultipartFile
import org.springframework.web.server.ResponseStatusException
import java.util.UUID

@Service
class AttachmentService(
    private val attachmentRepository: AttachmentRepository,
    private val mailRepository: MailRepository
) {

    fun uploadAttachment(mailId: UUID, file: MultipartFile): Attachment {
        val mail = mailRepository.findById(mailId).orElse(null)
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Mail wurde nicht gefunden: $mailId")

        requireOwner(mail.owner.id)

        if (mail.metaData?.status == MailStatus.SENT) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "Gesendete Mails können nicht mehr bearbeitet werden.")
        }

        if (file.isEmpty) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Die Datei darf nicht leer sein.")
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
        val mail = mailRepository.findById(mailId).orElse(null)
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Mail not found: $mailId")

        requireOwner(mail.owner.id)

        return attachmentRepository.findMetaByMailId(mailId)
    }

    fun getAttachment(id: UUID): Attachment {
        val attachment = attachmentRepository.findById(id).orElse(null)
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Anhang wurde nicht gefunden: $id")

        val ownerId = attachment.mail.owner.id
            ?: throw ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Der Besitzer der Anhang-Mail hat keine ID.")

        requireOwner(ownerId)

        return attachment
    }

    fun deleteAttachment(id: UUID) {
        val attachment = attachmentRepository.findById(id).orElse(null)
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Attachment not found: $id")

        val ownerId = attachment.mail.owner.id
            ?: throw ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Attachment mail owner has no id")

        requireOwner(ownerId)

        // Optional: bei SENT nicht löschen (wie Upload-Regel)
        if (attachment.mail.metaData?.status == MailStatus.SENT) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "Sent mails are read-only")
        }

        attachmentRepository.delete(attachment)
    }

    private fun requireOwner(resourceOwnerId: UUID?) {
        val currentUserId = CurrentUser.id()
        if (resourceOwnerId == null || resourceOwnerId != currentUserId) {
            throw ResponseStatusException(HttpStatus.FORBIDDEN, "Zugriff verweigert.")
        }
    }
}