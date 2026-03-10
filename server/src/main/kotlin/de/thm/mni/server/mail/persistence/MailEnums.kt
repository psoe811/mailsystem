package de.thm.mni.server.mail.persistence

enum class MailRecipientType {
    TO, CC, BCC, REPLY_TO
}

enum class MailStatus {
    DRAFT, SENT, ERROR, PENDING
}

enum class MailSource {
    INTERN, EXTERN
}