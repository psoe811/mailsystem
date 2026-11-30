package de.thm.mni.server.mail.web

import de.thm.mni.server.attachment.service.AttachmentService
import de.thm.mni.server.attachment.web.dto.AttachmentResponse
import de.thm.mni.server.mail.persistence.Mail
import de.thm.mni.server.mail.service.MailService
import de.thm.mni.server.mail.web.dto.*
import de.thm.mni.server.mail.web.mapper.MailResponseMapper
import jakarta.validation.Valid
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.web.bind.annotation.*
import org.springframework.http.HttpStatus
import org.springframework.web.server.ResponseStatusException
import java.util.UUID

@RestController
@RequestMapping("/mails")
class MailController(
    private val mailService: MailService,
    private val attachmentService: AttachmentService,
    private val mailResponseMapper: MailResponseMapper
) {

    @PostMapping
    fun create(@RequestBody @Valid request: CreateMailRequest): MailResponse {
        val mail = mailService.createMail(request)
        val attachments = attachmentService.listAttachments(mail.id!!)
        return mailResponseMapper.toResponse(mail, attachments)
    }

    @GetMapping("/{id}")
    fun get(@PathVariable id: UUID): MailResponse {
        val mail = mailService.getMail(id)
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Mail not found: $id")
        val attachments = attachmentService.listAttachments(mail.id!!)
        return mailResponseMapper.toResponse(mail, attachments)
    }

    @GetMapping
    fun listMyMails(
        @RequestParam(defaultValue = "INBOX") folder: MailFolder,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int
    ): MailListResponse {

        val pageable = PageRequest.of(page, size)

        println("MAIL LIST REQUEST -> folder=$folder, page=$page, size=$size")

        val resultPage = mailService.listMyMails(folder, pageable)

        println("MAIL LIST RESULT -> number=${resultPage.number}, totalPages=${resultPage.totalPages}, totalItems=${resultPage.totalElements}")
        println("MAIL IDS -> " + resultPage.content.joinToString(", ") { it.id.toString() })

        resultPage.content.forEachIndexed { index, mail ->
            println(
                "MAIL[$index] id=${mail.id} subject=${mail.subject} createdAt=${mail.metaData?.createdAt} updatedAt=${mail.metaData?.updatedAt} sentAt=${mail.metaData?.sentAt}"
            )
        }

        return MailListResponse(
            items = resultPage.content.map { mail ->
                val attachments = attachmentService.listAttachments(mail.id!!)
                mailResponseMapper.toResponse(mail, attachments)
            },
            page = resultPage.number,
            size = resultPage.size,
            totalItems = resultPage.totalElements,
            totalPages = resultPage.totalPages
        )
    }

    @PutMapping("/{id}")
    fun update(@PathVariable id: UUID, @RequestBody @Valid request: UpdateMailRequest): MailResponse {
        val updated = mailService.updateMail(id, request)
        val attachments = attachmentService.listAttachments(updated.id!!)
        return mailResponseMapper.toResponse(updated, attachments)
    }

    @DeleteMapping("/{id}")
    fun delete(@PathVariable id: UUID) {
        mailService.deleteMail(id)
    }

    @PostMapping("/{id}/transmission")
    fun transmit(@PathVariable id: UUID): MailResponse {
        val sent = mailService.sendMail(id)
        val attachments = attachmentService.listAttachments(sent.id!!)
        return mailResponseMapper.toResponse(sent, attachments)
    }

    @GetMapping("/{id}/debug-attachments")
    fun debugAttachments(@PathVariable id: UUID): List<AttachmentResponse> {
        return attachmentService.listAttachments(id).map { p ->
            AttachmentResponse(
                id = p.id,
                mailId = p.mailId,
                fileName = p.fileName,
                mediaType = p.mediaType,
                size = p.size
            )
        }
    }


}