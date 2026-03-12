package de.thm.mni.server.mail.web.dto

import jakarta.validation.Valid
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Size
import java.util.UUID

data class CreateMailRequest(

    @field:NotBlank(message = "Bitte geben Sie einen Betreff ein")
    val subject: String,

    @field:NotBlank(message = "Bitte geben Sie einen Inhalt ein")
    val content: String,

    @field:Size(min = 1, message = "Bitte geben Sie mindestens einen Empfänger an")
    @field:Valid
    val recipients: List<MailRecipientDto> = emptyList()

)

