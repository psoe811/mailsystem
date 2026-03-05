package de.thm.mni.server.mail.persistence

import jakarta.persistence.*
import java.time.LocalDateTime
import java.util.UUID

@Entity
@Table(name = "mail_metadata")
open class MailMetaData(

    @Column(name = "created_at", nullable = false)
    open var createdAt: LocalDateTime,

    @Column(name = "updated_at", nullable = false)
    open var updatedAt: LocalDateTime,

    @Column(name = "sent_at", nullable = true)
    open var sentAt: LocalDateTime? = null,

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    open var status: MailStatus,

    @Enumerated(EnumType.STRING)
    @Column(name = "source", nullable = false)
    open var source: MailSource,

    @Column(name = "from_address")
    open var fromAddress: String? = null,


    // FK: mail_metadata.mail_id -> mails.id  (und gleichzeitig PK)
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "mail_id", nullable = false)
    @MapsId
    open var mail: Mail,
) {

    @Id
    open var id: UUID? = null

    protected constructor() : this(
        createdAt = LocalDateTime.now(),
        updatedAt = LocalDateTime.now(),
        status = MailStatus.DRAFT,
        source = MailSource.INTERN,
        mail = Mail("", "", de.thm.mni.server.user.persistence.User("", ""))
    )
}