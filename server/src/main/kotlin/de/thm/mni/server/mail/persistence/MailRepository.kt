package de.thm.mni.server.mail.persistence

import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface MailRepository : JpaRepository<Mail, UUID> {

    fun findAllByOwnerId(ownerId: UUID, pageable: Pageable): Page<Mail>

    @Query(
        """
        select m
        from Mail m
        join m.metaData md
        where m.owner.id = :ownerId
          and md.status = :status
        order by coalesce(md.updatedAt, md.createdAt) desc, m.id desc
        """
    )
    fun findDraftsOrdered(
        @Param("ownerId") ownerId: UUID,
        @Param("status") status: MailStatus,
        pageable: Pageable
    ): Page<Mail>

    @Query(
        """
        select m
        from Mail m
        join m.metaData md
        where m.owner.id = :ownerId
          and md.status = :status
          and md.source = :source
        order by coalesce(md.sentAt, md.createdAt) desc, m.id desc
        """
    )
    fun findMailsOrderedBySentAt(
        @Param("ownerId") ownerId: UUID,
        @Param("status") status: MailStatus,
        @Param("source") source: MailSource,
        pageable: Pageable
    ): Page<Mail>
}