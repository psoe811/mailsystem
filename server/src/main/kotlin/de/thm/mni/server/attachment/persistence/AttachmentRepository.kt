package de.thm.mni.server.attachment.persistence

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface AttachmentRepository : JpaRepository<Attachment, UUID> {

    fun findAllByMail_Id(mailId: UUID): List<Attachment>

    @Query("""
        select a.id as id,
               a.fileName as fileName,
               a.mediaType as mediaType,
               a.size as size,
               a.mail.id as mailId
        from Attachment a
        where a.mail.id = :mailId
    """)
    fun findMetaByMailId(@Param("mailId") mailId: UUID): List<AttachmentMetaProjection>
}