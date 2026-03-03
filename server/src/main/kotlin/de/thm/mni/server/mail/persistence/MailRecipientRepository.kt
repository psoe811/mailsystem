package de.thm.mni.server.mail.persistence

import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface MailRecipientRepository : JpaRepository<MailRecipient, UUID>