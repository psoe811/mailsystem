package de.thm.mni.server.mail.web.dto

import de.thm.mni.server.mail.persistence.MailRecipientType

data class MailRecipientDto(
    val address: String,
    val type: MailRecipientType
)