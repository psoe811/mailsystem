package de.thm.mni.server.mail.persistence
import de.thm.mni.server.user.persistence.User

import jakarta.persistence.*
import java.util.UUID

@Entity
@Table(name = "mail_recipients")
open class MailRecipient(

    @Column(name = "address", nullable = false)
    open var address: String,

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false)
    open var type: MailRecipientType,

    // FK: mail_recipients.mail_id -> mails.id
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "mail_id", nullable = false)
    open var mail: Mail,
) {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    open var id: UUID? = null

    protected constructor() : this(address = "", type = MailRecipientType.TO, mail = Mail("", "", User("", "")))
}