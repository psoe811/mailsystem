package de.thm.mni.server.mail.persistence

import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface MailRepository : JpaRepository<Mail, UUID> {

    fun findAllByOwnerId(ownerId: UUID, pageable: Pageable): Page<Mail>

    fun findAllByOwnerIdAndMetaData_Status(ownerId: UUID, status: MailStatus, pageable: Pageable): Page<Mail>

    fun findAllByOwnerIdAndMetaData_StatusAndMetaData_Source(
        ownerId: UUID,
        status: MailStatus,
        source: MailSource,
        pageable: Pageable
    ): Page<Mail>
}