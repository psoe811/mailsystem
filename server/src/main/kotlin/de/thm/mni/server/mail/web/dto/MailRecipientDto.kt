package de.thm.mni.server.mail.web.dto

import de.thm.mni.server.mail.persistence.MailRecipientType
import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank

data class MailRecipientDto(
    @field:NotBlank(message = "Recipient address must not be blank")
    @field:Email(message = "Recipient address must be a valid email")
    val address: String,

    val type: MailRecipientType
)