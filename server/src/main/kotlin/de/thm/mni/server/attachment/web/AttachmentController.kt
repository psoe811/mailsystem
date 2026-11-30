package de.thm.mni.server.attachment.web

import de.thm.mni.server.attachment.persistence.Attachment
import de.thm.mni.server.attachment.service.AttachmentService
import de.thm.mni.server.attachment.web.dto.AttachmentResponse
import org.springframework.core.io.ByteArrayResource
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import org.springframework.web.multipart.MultipartFile
import java.util.UUID

@RestController
class AttachmentController(
    private val attachmentService: AttachmentService
) {

    @PostMapping("/mails/{mailId}/attachments", consumes = ["multipart/form-data"])
    fun upload(
        @PathVariable mailId: UUID,
        @RequestPart("file") file: MultipartFile
    ): AttachmentResponse {

        val attachment = attachmentService.uploadAttachment(mailId, file)

        return toResponse(attachment)
    }

    @GetMapping("/mails/{mailId}/attachments")
    fun list(@PathVariable mailId: UUID): List<AttachmentResponse> {
        return attachmentService.listAttachments(mailId).map { p ->
            AttachmentResponse(
                id = p.id,
                mailId = p.mailId,
                fileName = p.fileName,
                mediaType = p.mediaType,
                size = p.size
            )
        }
    }

    @GetMapping("/attachments/{id}")
    fun download(@PathVariable id: UUID): ResponseEntity<ByteArrayResource> {

        val attachment = attachmentService.getAttachment(id)

        val resource = ByteArrayResource(attachment.fileData)

        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType(attachment.mediaType))
            .header(
                HttpHeaders.CONTENT_DISPOSITION,
                "attachment; filename=\"${attachment.fileName}\""
            )
            .body(resource)
    }

    @DeleteMapping("/attachments/{id}")
    fun delete(@PathVariable id: UUID) {

        attachmentService.deleteAttachment(id)
    }

    private fun toResponse(a: Attachment): AttachmentResponse {

        return AttachmentResponse(
            id = a.id!!,
            mailId = a.mail.id!!,
            fileName = a.fileName,
            mediaType = a.mediaType,
            size = a.size
        )
    }
}