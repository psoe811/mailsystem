package de.thm.mni.server.mail.service

import de.thm.mni.server.mail.persistence.MailRepository
import de.thm.mni.server.mail.persistence.MailStatus
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException
import java.time.LocalDateTime
import java.util.UUID

@Service
class MailTransmissionStateService(
    private val mailRepository: MailRepository
) {

    @Transactional
    fun markPending(mailId: UUID) {
        val mail = mailRepository.findById(mailId).orElse(null)
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Mail wurde nicht gefunden.")

        val meta = mail.metaData
            ?: throw ResponseStatusException(HttpStatus.CONFLICT, "Die Mail enthält keine Metadaten.")

        meta.status = MailStatus.PENDING
        meta.updatedAt = LocalDateTime.now()

        mailRepository.saveAndFlush(mail)
    }

    @Transactional
    fun markSent(mailId: UUID, senderEmail: String) {
        val mail = mailRepository.findById(mailId).orElse(null)
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Mail not found")

        val meta = mail.metaData
            ?: throw ResponseStatusException(HttpStatus.CONFLICT, "Mail has no metadata")

        meta.status = MailStatus.SENT
        meta.sentAt = LocalDateTime.now()
        meta.updatedAt = LocalDateTime.now()
        meta.fromAddress = senderEmail

        mailRepository.saveAndFlush(mail)
    }

    @Transactional
    fun markError(mailId: UUID, senderEmail: String) {
        val mail = mailRepository.findById(mailId).orElse(null)
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Mail not found")

        val meta = mail.metaData
            ?: throw ResponseStatusException(HttpStatus.CONFLICT, "Mail has no metadata")

        meta.status = MailStatus.ERROR
        meta.updatedAt = LocalDateTime.now()
        meta.fromAddress = senderEmail

        mailRepository.saveAndFlush(mail)
    }
}