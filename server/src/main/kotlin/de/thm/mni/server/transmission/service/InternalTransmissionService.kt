package de.thm.mni.server.transmission.service

import de.thm.mni.server.attachment.persistence.Attachment
import de.thm.mni.server.attachment.persistence.AttachmentRepository
import de.thm.mni.server.mail.persistence.Mail
import de.thm.mni.server.mail.persistence.MailMetaData
import de.thm.mni.server.mail.persistence.MailRecipient
import de.thm.mni.server.mail.persistence.MailRepository
import de.thm.mni.server.mail.persistence.MailSource
import de.thm.mni.server.mail.persistence.MailStatus
import de.thm.mni.server.user.persistence.UserRepository
import de.thm.mni.server.mail.persistence.MailRecipientType
import org.springframework.stereotype.Service
import java.time.LocalDateTime
import org.springframework.transaction.annotation.Transactional

@Service
class InternalTransmissionService(
    private val userRepository: UserRepository,
    private val mailRepository: MailRepository,
    private val attachmentRepository: AttachmentRepository
) : TransmissionService {

    @Transactional
    override fun deliver(sentMail: Mail) {
        val senderEmail = sentMail.owner.email
        val originalMailId = sentMail.id ?: return

        // Attachments einmal laden
        val originalAttachments = attachmentRepository.findAllByMail_Id(originalMailId)

        sentMail.recipients
            .filter {
                it.type == MailRecipientType.TO ||
                        it.type == MailRecipientType.CC ||
                        it.type == MailRecipientType.BCC }
            .forEach { r ->
            val recipientUser = userRepository.findByEmail(r.address) ?: return@forEach

            val inboxMail = Mail(
                subject = sentMail.subject,
                content = sentMail.content,
                owner = recipientUser
            )

            inboxMail.metaData = MailMetaData(
                createdAt = LocalDateTime.now(),
                updatedAt = LocalDateTime.now(),
                sentAt = sentMail.metaData?.sentAt,
                status = MailStatus.SENT,
                source = MailSource.EXTERN,
                fromAddress = senderEmail,
                mail = inboxMail
            )

            // optional: was du aktuell machst (Empfänger in Inbox speichern)
            inboxMail.recipients.add(
                MailRecipient(
                    address = recipientUser.email,
                    type = r.type,
                    mail = inboxMail
                )
            )

            mailRepository.save(inboxMail)

            // Attachments kopieren
            originalAttachments.forEach { a ->
                val copy = Attachment(
                    mediaType = a.mediaType,
                    fileName = a.fileName,
                    size = a.size,
                    fileData = a.fileData,
                    mail = inboxMail
                )
                attachmentRepository.save(copy)
            }
        }
    }
}