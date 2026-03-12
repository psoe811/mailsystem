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

        val originalAttachments = attachmentRepository.findAllByMail_Id(originalMailId)

        val deliveryRecipients = sentMail.recipients.filter {
            it.type == MailRecipientType.TO ||
                    it.type == MailRecipientType.CC ||
                    it.type == MailRecipientType.BCC
        }

        val visibleRecipients = sentMail.recipients.filter {
            it.type == MailRecipientType.TO ||
                    it.type == MailRecipientType.CC
        }

        val replyToRecipients = sentMail.recipients.filter {
            it.type == MailRecipientType.REPLY_TO
        }

        deliveryRecipients.forEach { actualRecipient ->
            val recipientUser = userRepository.findByEmail(actualRecipient.address) ?: return@forEach

            val inboxMail = Mail(
                subject = sentMail.subject,
                content = sentMail.content,
                owner = recipientUser
            )

            inboxMail.metaData = MailMetaData(
                createdAt = LocalDateTime.now(),
                updatedAt = LocalDateTime.now(),
                sentAt = LocalDateTime.now(),
                status = MailStatus.SENT,
                source = MailSource.EXTERN,
                fromAddress = senderEmail,
                mail = inboxMail
            )

            // Sichtbare Empfänger übernehmen: TO + CC
            visibleRecipients.forEach { visibleRecipient ->
                inboxMail.recipients.add(
                    MailRecipient(
                        address = visibleRecipient.address,
                        type = visibleRecipient.type,
                        mail = inboxMail
                    )
                )
            }

            // Reply-To ebenfalls übernehmen
            replyToRecipients.forEach { replyTo ->
                inboxMail.recipients.add(
                    MailRecipient(
                        address = replyTo.address,
                        type = MailRecipientType.REPLY_TO,
                        mail = inboxMail
                    )
                )
            }

            mailRepository.save(inboxMail)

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