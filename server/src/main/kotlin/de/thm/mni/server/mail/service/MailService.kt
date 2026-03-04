package de.thm.mni.server.mail.service

import de.thm.mni.server.mail.persistence.*
import de.thm.mni.server.mail.web.dto.CreateMailRequest
import de.thm.mni.server.mail.web.dto.UpdateMailRequest
import de.thm.mni.server.user.persistence.UserRepository
import org.springframework.stereotype.Service
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import java.time.LocalDateTime
import java.util.UUID

@Service
class MailService(
    private val mailRepository: MailRepository,
    private val userRepository: UserRepository
) {

    fun createMail(request: CreateMailRequest): Mail {
        val owner = userRepository.findById(request.ownerId).orElse(null)
            ?: throw IllegalArgumentException("User not found: ${request.ownerId}")

        requireNonBlank("subject", request.subject)
        requireNonBlank("content", request.content)
        require(request.recipients.isNotEmpty()) { "At least one recipient is required" }

        val mail = Mail(
            subject = request.subject,
            content = request.content,
            owner = owner
        )
        // Recipients
        request.recipients.forEach { r ->
            mail.recipients.add(
                MailRecipient(
                    address = r.address,
                    type = r.type,
                    mail = mail
                )
            )
        }

        // MetaData: Draft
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
        return mailRepository.findById(id).orElse(null)
    }

    fun listMailsByOwner(ownerId: UUID): List<Mail> {
        return mailRepository.findAllByOwnerId(ownerId)
    }

    fun listMailsByOwner(ownerId: UUID, pageable: Pageable): Page<Mail> {
        return mailRepository.findAllByOwnerId(ownerId, pageable)
    }

    fun updateMail(mailId: UUID, request: UpdateMailRequest): Mail {
        val mail = mailRepository.findById(mailId).orElse(null)
            ?: throw IllegalArgumentException("Mail not found: $mailId")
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

    fun sendMail(mailId: UUID): Mail {
        val mail = mailRepository.findById(mailId).orElse(null)
            ?: throw IllegalArgumentException("Mail not found: $mailId")

        val meta = mail.metaData ?: throw IllegalStateException("MailMetaData missing for mail: $mailId")

        // 1) Nur Draft darf gesendet werden
        if (meta.status == MailStatus.SENT) {
            throw IllegalStateException("Mail is already sent")
        }

        // 2) Muss mindestens einen Empfänger haben
        require(mail.recipients.isNotEmpty()) { "At least one recipient is required" }

        // 3) Status + Zeiten setzen
        meta.status = MailStatus.SENT
        meta.sentAt = LocalDateTime.now()
        meta.updatedAt = LocalDateTime.now()

        // 4) Inbox-Kopien für interne Empfänger erzeugen
        deliverToInternalRecipients(mail)

        // 5) Original-Mail speichern (Outbox)
        return mailRepository.save(mail)
    }

    fun deleteMail(id: UUID) {
        if (!mailRepository.existsById(id)) {
            throw IllegalArgumentException("Mail not found: $id")
        }
        mailRepository.deleteById(id)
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
}