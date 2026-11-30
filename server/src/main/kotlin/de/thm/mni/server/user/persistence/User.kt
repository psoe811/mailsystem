package de.thm.mni.server.user.persistence

import de.thm.mni.server.mail.persistence.Mail
import jakarta.persistence.*
import java.util.UUID

@Entity
@Table(name = "users")
open class User(

    @Column(name = "email", nullable = false, unique = true)
    open var email: String,

    @Column(name = "password_hash", nullable = false)
    open var passwordHash: String,
) {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    open var id: UUID? = null

    @OneToMany(mappedBy = "owner", cascade = [CascadeType.ALL], orphanRemoval = true)
    open var mails: MutableList<Mail> = mutableListOf()

    protected constructor() : this(email = "", passwordHash = "")
}