package de.thm.mni.server.attachment.persistence

import de.thm.mni.server.mail.persistence.Mail
import jakarta.persistence.*
import java.util.UUID

@Entity
@Table(name = "attachments")
open class Attachment(

    @Column(name = "media_type", nullable = false)
    open var mediaType: String,

    @Column(name = "file_name", nullable = false)
    open var fileName: String,

    @Column(name = "size", nullable = false)
    open var size: Long,

    @Lob
    @Basic(fetch = FetchType.LAZY)
    @Column(name = "file_data", nullable = false)
    open var fileData: ByteArray,

    // FK: attachments.mail_id -> mails.id
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "mail_id", nullable = false)
    open var mail: Mail,
) {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    open var id: UUID? = null

    protected constructor() : this(
        mediaType = "application/octet-stream",
        fileName = "",
        size = 0L,
        fileData = byteArrayOf(),
        mail = Mail("", "", de.thm.mni.server.user.persistence.User("", ""))
    )
}