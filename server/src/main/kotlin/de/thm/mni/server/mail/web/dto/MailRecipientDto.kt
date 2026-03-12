package de.thm.mni.server.mail.web.dto

import de.thm.mni.server.mail.persistence.MailRecipientType
import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank

data class MailRecipientDto(
    @field:NotBlank(message = "Bitte geben Sie eine E-Mail-Adresse an")
    @field:Email(message = "Bitte geben Sie eine gültige E-Mail-Adresse an.")

    val address: String,
    val type: MailRecipientType
)