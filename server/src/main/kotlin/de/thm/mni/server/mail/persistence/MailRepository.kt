package de.thm.mni.server.mail.persistence

import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable

interface MailRepository : JpaRepository<Mail, UUID> {
    fun findAllByOwnerId(ownerId: UUID): List<Mail>

    fun findAllByOwnerId(ownerId: UUID, pageable: Pageable): Page<Mail>

}