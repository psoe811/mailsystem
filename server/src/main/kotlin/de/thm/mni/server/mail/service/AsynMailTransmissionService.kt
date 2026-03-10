package de.thm.mni.server.mail.service

import de.thm.mni.server.mail.persistence.MailStatus
import de.thm.mni.server.mail.persistence.MailRepository
import de.thm.mni.server.transmission.service.TransmissionService
import org.springframework.scheduling.annotation.Async
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDateTime
import java.util.UUID

@Service
class AsyncMailTransmissionService(
    private val mailRepository: MailRepository,
    private val transmissionService: TransmissionService,
    private val mailTransmissionStateService: MailTransmissionStateService
) {

    @Async
    @Transactional
    fun sendMailAsync(mailId: UUID, senderEmail: String) {
        val mail = mailRepository.findById(mailId).orElse(null) ?: return

        try {
            transmissionService.deliver(mail)
            mailTransmissionStateService.markSent(mailId, senderEmail)
        } catch (ex: Exception) {
            mailTransmissionStateService.markError(mailId, senderEmail)
        }
    }
}