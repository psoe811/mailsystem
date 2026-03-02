package de.thm.mni.server.mail.persistence

import de.thm.mni.server.attachment.persistence.Attachment
import de.thm.mni.server.user.persistence.User
import jakarta.persistence.*
import java.util.UUID

@Entity
@Table(name = "mails")
open class Mail(

    @Column(name = "subject", nullable = false)
    open var subject: String,

    @Column(name = "content", nullable = false)
    open var content: String,

    // FK: mails.owner_id -> users.id
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false)
    open var owner: User,
) {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    open var id: UUID? = null

    // FK liegt in MailRecipient.mail_id
    @OneToMany(mappedBy = "mail", cascade = [CascadeType.ALL], orphanRemoval = true)
    open var recipients: MutableList<MailRecipient> = mutableListOf()

    // FK liegt in Attachment.mail_id
    @OneToMany(mappedBy = "mail", cascade = [CascadeType.ALL], orphanRemoval = true)
    open var attachments: MutableList<Attachment> = mutableListOf()

    // FK liegt in MailMetaData.mail_id (shared primary key via MapsId)
    @OneToOne(mappedBy = "mail", cascade = [CascadeType.ALL], orphanRemoval = true, fetch = FetchType.LAZY)
    open var metaData: MailMetaData? = null

    protected constructor() : this(subject = "", content = "", owner = User("", ""))
}