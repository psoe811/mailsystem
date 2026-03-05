package de.thm.mni.server.mail.service

import de.thm.mni.server.mail.persistence.*
import de.thm.mni.server.mail.web.dto.CreateMailRequest
import de.thm.mni.server.mail.web.dto.UpdateMailRequest
import de.thm.mni.server.user.persistence.UserRepository
import de.thm.mni.server.auth.security.CurrentUser
import de.thm.mni.server.mail.web.dto.MailFolder
import org.springframework.stereotype.Service
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.http.HttpStatus
import org.springframework.web.server.ResponseStatusException
import java.time.LocalDateTime
import java.util.UUID

@Service
class MailService(
    private val mailRepository: MailRepository,
    private val userRepository: UserRepository
) {

    fun createMail(request: CreateMailRequest): Mail {
        val ownerId = CurrentUser.id()

        val owner = userRepository.findById(ownerId).orElse(null)
            ?: throw IllegalArgumentException("User not found: $ownerId")

        val mail = Mail(
            subject = request.subject,
            content = request.content,
            owner = owner
        )

        request.recipients.forEach { r ->
            mail.recipients.add(
                MailRecipient(
                    address = r.address,
                    type = r.type,
                    mail = mail
                )
            )
        }

        mail.metaData = MailMetaData(
            createdAt = LocalDateTime.now(),
            updatedAt = LocalDateTime.now(),
            sentAt = null,
            status = MailStatus.DRAFT,
            source = MailSource.INTERN,
            mail = mail
        )

        return mailRepository.save(mail)
    }
    fun getMail(id: UUID): Mail? {
        val mail = mailRepository.findById(id).orElse(null) ?: return null
        requireOwner(mail)
        return mail
    }

    fun listMyMails(folder: MailFolder, pageable: Pageable): Page<Mail> {
        val ownerId = CurrentUser.id()

        return when (folder) {
            MailFolder.DRAFTS ->
                mailRepository.findAllByOwnerIdAndMetaData_Status(ownerId, MailStatus.DRAFT, pageable)

            MailFolder.SENT ->
                mailRepository.findAllByOwnerIdAndMetaData_StatusAndMetaData_Source(
                    ownerId, MailStatus.SENT, MailSource.INTERN, pageable
                )

            MailFolder.INBOX ->
                mailRepository.findAllByOwnerIdAndMetaData_StatusAndMetaData_Source(
                    ownerId, MailStatus.SENT, MailSource.EXTERN, pageable
                )
        }
    }


    fun updateMail(mailId: UUID, request: UpdateMailRequest): Mail {
        val mail = mailRepository.findById(mailId).orElse(null)
            ?: throw IllegalArgumentException("Mail not found: $mailId")

        requireOwner(mail)

        if (mail.metaData?.status == MailStatus.SENT) {
            throw IllegalStateException("Sent mails are read-only")
        }

        request.subject?.let { newSubject ->
            requireNonBlank("subject", newSubject)
        }

        request.content?.let { newContent ->
            requireNonBlank("content", newContent)
        }

        request.recipients?.let { newRecipients ->
            require(newRecipients.isNotEmpty()) { "At least one recipient is required" }
        }



        // subject/content: nur ändern wenn nicht null
        request.subject?.let { mail.subject = it }
        request.content?.let { mail.content = it }

        // recipients: null => unverändert, sonst ersetzen
        if (request.recipients != null) {
            mail.recipients.clear()
            request.recipients.forEach { r ->
                mail.recipients.add(
                    MailRecipient(
                        address = r.address,
                        type = r.type,
                        mail = mail
                    )
                )
            }
        }

        // metaData updatedAt aktualisieren (falls vorhanden)
        mail.metaData?.updatedAt = LocalDateTime.now()

        return mailRepository.save(mail)
    }

    fun sendMail(id: UUID): Mail {

        val mail = mailRepository.findById(id).orElse(null)
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Mail not found")

        requireOwner(mail)

        val meta = mail.metaData ?: throw ResponseStatusException(
            HttpStatus.CONFLICT,
            "Mail has no metadata"
        )

        if (meta.status == MailStatus.SENT) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "Mail already sent")
        }

        if (mail.recipients.isEmpty()) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Mail has no recipients")
        }

        val sender = mail.owner
        val senderEmail = sender.email

        meta.status = MailStatus.SENT
        meta.sentAt = LocalDateTime.now()
        meta.updatedAt = LocalDateTime.now()
        meta.fromAddress = senderEmail

        mailRepository.save(mail)

        // Inbox Kopien erstellen
        mail.recipients.forEach { r ->

            val recipientUser = userRepository.findByEmail(r.address) ?: return@forEach

            val inboxMail = Mail(
                subject = mail.subject,
                content = mail.content,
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

            inboxMail.recipients.add(
                MailRecipient(
                    address = recipientUser.email,
                    type = r.type,
                    mail = inboxMail
                )
            )

            mailRepository.save(inboxMail)
        }

        return mail
    }
    fun deleteMail(id: UUID) {
        val mail = mailRepository.findById(id).orElse(null)
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Mail not found: $id")

        requireOwner(mail)

        mailRepository.delete(mail)
    }

    private fun requireNonBlank(fieldName: String, value: String) {
        require(value.isNotBlank()) { "$fieldName must not be blank" }
    }

    private fun deliverToInternalRecipients(sentMail: Mail) {
        // Empfänger-Adressen deduplizieren, damit nicht doppelt zugestellt wird
        val uniqueRecipientAddresses = sentMail.recipients
            .map { it.address.trim().lowercase() }
            .toSet()

        for (address in uniqueRecipientAddresses) {

            // Wenn Empfänger im System existiert -> Inbox-Mail anlegen
            val recipientUser = userRepository.findByEmail(address) ?: continue

            // Optional: nicht an sich selbst "zustellen"
            // (falls du das willst, kannst du diese Zeile drin lassen)
            if (sentMail.owner.email.equals(address, ignoreCase = true)) continue

            val inboxMail = Mail(
                subject = sentMail.subject,
                content = sentMail.content,
                owner = recipientUser
            )

            // Recipients kopieren (damit Empfänger in Inbox sieht, an wen es ging)
            sentMail.recipients.forEach { r ->
                inboxMail.recipients.add(
                    MailRecipient(
                        address = r.address,
                        type = r.type,
                        mail = inboxMail
                    )
                )
            }

            // MetaData für Inbox-Kopie
            inboxMail.metaData = MailMetaData(
                createdAt = LocalDateTime.now(),
                updatedAt = LocalDateTime.now(),
                sentAt = sentMail.metaData?.sentAt,
                status = MailStatus.SENT,
                source = MailSource.EXTERN, // Inbox markieren
                mail = inboxMail
            )

            mailRepository.save(inboxMail)
        }
    }

    private fun requireOwner(mail: Mail) {
        val currentUserId = CurrentUser.id()
        val ownerId = mail.owner.id ?: throw IllegalStateException("Mail owner has no id")
        if (ownerId != currentUserId) {
            throw IllegalStateException("Forbidden: not owner of this mail")
        }
    }

    fun listMyMails(pageable: Pageable): Page<Mail> {
        return mailRepository.findAllByOwnerId(CurrentUser.id(), pageable)
    }
}