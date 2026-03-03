package de.thm.mni.server.mail.web.dto

import jakarta.validation.Valid
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Size
import java.util.UUID

data class CreateMailRequest(
    @field:NotNull(message = "ownerId is required")
    val ownerId: UUID,

    @field:NotBlank(message = "subject must not be blank")
    val subject: String,

    @field:NotBlank(message = "content must not be blank")
    val content: String,

    @field:Size(min = 1, message = "At least one recipient is required")
    @field:Valid
    val recipients: List<MailRecipientDto> = emptyList()

)

