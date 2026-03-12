package de.thm.mni.server.mail.service

import de.thm.mni.server.attachment.persistence.AttachmentRepository
import de.thm.mni.server.mail.persistence.*
import de.thm.mni.server.mail.web.dto.CreateMailRequest
import de.thm.mni.server.mail.web.dto.UpdateMailRequest
import de.thm.mni.server.user.persistence.UserRepository
import de.thm.mni.server.transmission.service.TransmissionService
import de.thm.mni.server.auth.security.CurrentUser
import de.thm.mni.server.mail.web.dto.MailFolder
import de.thm.mni.server.attachment.persistence.Attachment
import org.springframework.stereotype.Service
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.http.HttpStatus
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException
import java.time.LocalDateTime
import java.util.UUID

@Service
class MailService(
    private val mailRepository: MailRepository,
    private val userRepository: UserRepository,
    private val attachmentRepository: AttachmentRepository,
    private val transmissionService: TransmissionService,
    private val mailTransmissionStateService: MailTransmissionStateService,
    private val asyncMailTransmissionService: AsyncMailTransmissionService
) {

    fun createMail(request: CreateMailRequest): Mail {
        val ownerId = CurrentUser.id()

        val owner = userRepository.findById(ownerId).orElse(null)
            ?: throw IllegalArgumentException("Benutzer wurde nicht gefunden: $ownerId")

        validateRecipients(request.recipients)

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
                mailRepository.findDraftsOrdered(ownerId, MailStatus.DRAFT, pageable)

            MailFolder.SENT ->
                mailRepository.findMailsOrderedBySentAt(
                    ownerId,
                    MailStatus.SENT,
                    MailSource.INTERN,
                    pageable
                )

            MailFolder.INBOX ->
                mailRepository.findMailsOrderedBySentAt(
                    ownerId,
                    MailStatus.SENT,
                    MailSource.EXTERN,
                    pageable
                )
        }
    }


    fun updateMail(mailId: UUID, request: UpdateMailRequest): Mail {
        val mail = mailRepository.findById(mailId).orElse(null)
            ?: throw IllegalArgumentException("Mail not found: $mailId")

        requireOwner(mail)

        if (mail.metaData?.status == MailStatus.SENT) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "Gesendete Mails können nicht mehr bearbeitet werden.")        }

        request.subject?.let { newSubject ->
            requireNonBlank("subject", newSubject)
        }

        request.content?.let { newContent ->
            requireNonBlank("content", newContent)
        }

        request.recipients?.let { newRecipients ->
            if (newRecipients.isEmpty()) {
                throw ResponseStatusException(HttpStatus.BAD_REQUEST, "At least one recipient is required")
            }
            validateRecipients(newRecipients)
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

    @Transactional
    fun sendMail(id: UUID): Mail {
        val mail = mailRepository.findById(id).orElse(null)
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Mail wurde nicht gefunden.")

        requireOwner(mail)

        val meta = mail.metaData ?: throw ResponseStatusException(HttpStatus.CONFLICT, "Die Mail enthält keine Metadaten.")


        if (meta.status == MailStatus.SENT) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "Die Mail wurde bereits gesendet.")
        }

        if (meta.status == MailStatus.PENDING) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "Die Mail wurde bereits gesendet.")
        }

        if (mail.recipients.isEmpty()) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Die Mail hat keine Empfänger.")
        }

        validateCurrentRecipients(mail)

        mailTransmissionStateService.markPending(id)

        val refreshedMail = mailRepository.findById(id).orElseThrow {
            ResponseStatusException(HttpStatus.NOT_FOUND, "Die Mail wurde nach der Statusänderung nicht gefunden.")        }

        val senderEmail = refreshedMail.owner.email
        asyncMailTransmissionService.sendMailAsync(refreshedMail.id!!, senderEmail)

        return refreshedMail
    }

    fun deleteMail(id: UUID) {
        val mail = mailRepository.findById(id).orElse(null)
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Mail wurde nicht gefunden: $id")

        requireOwner(mail)

        mailRepository.delete(mail)
    }

    private fun requireNonBlank(fieldName: String, value: String) {
        require(value.isNotBlank()) {
            when (fieldName) {
                "subject" -> "Der Betreff darf nicht leer sein."
                "content" -> "Der Inhalt darf nicht leer sein."
                else -> "Das Feld '$fieldName' darf nicht leer sein."
            }
        }
    }



    private fun requireOwner(mail: Mail) {
        val currentUserId = CurrentUser.id()
        val ownerId = mail.owner.id
            ?: throw ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Der Besitzer der Mail hat keine ID.")

        if (ownerId != currentUserId) {
            throw ResponseStatusException(HttpStatus.FORBIDDEN, "Zugriff verweigert.")
        }
    }

    fun listMyMails(pageable: Pageable): Page<Mail> {
        return mailRepository.findAllByOwnerId(CurrentUser.id(), pageable)
    }

    private fun validateRecipients(recipients: List<de.thm.mni.server.mail.web.dto.MailRecipientDto>) {
        val hasRealRecipient = recipients.any {
            it.type == MailRecipientType.TO ||
                    it.type == MailRecipientType.CC ||
                    it.type == MailRecipientType.BCC
        }

        if (!hasRealRecipient) {
            throw ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Bitte geben Sie mindestens einen Empfänger in An, Cc oder Bcc an."
            )
        }

        val missingUsers = recipients
            .filter {
                it.type == MailRecipientType.TO ||
                        it.type == MailRecipientType.CC ||
                        it.type == MailRecipientType.BCC ||
                        it.type == MailRecipientType.REPLY_TO
            }
            .map { it.address.trim().lowercase() }
            .distinct()
            .filter { userRepository.findByEmail(it) == null }

        if (missingUsers.isNotEmpty()) {
            throw ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Empfängeradresse existiert nicht ${missingUsers.joinToString(", ")}"
            )
        }
    }

    private fun validateCurrentRecipients(mail: Mail) {
        val realRecipients = mail.recipients.filter {
            it.type == MailRecipientType.TO ||
                    it.type == MailRecipientType.CC ||
                    it.type == MailRecipientType.BCC
        }

        if (realRecipients.isEmpty()) {
            throw ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "At least one TO, CC or BCC recipient is required"
            )
        }

        val missingUsers = realRecipients
            .map { it.address.trim().lowercase() }
            .distinct()
            .filter { userRepository.findByEmail(it) == null }

        if (missingUsers.isNotEmpty()) {
            throw ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Empfänger existiert nicht: ${missingUsers.joinToString(", ")}"
            )
        }
    }


}