package de.thm.mni.server.auth.security

import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.core.userdetails.UserDetails
import java.util.UUID

object CurrentUser {

    fun id(): UUID {
        val auth = SecurityContextHolder.getContext().authentication
            ?: throw IllegalStateException("No authentication in security context")

        val principal = auth.principal

        val subject = when (principal) {
            is UserDetails -> principal.username
            is String -> principal
            else -> throw IllegalStateException("Unsupported principal type: ${principal::class.qualifiedName}")
        }

        return runCatching { UUID.fromString(subject) }
            .getOrElse { throw IllegalStateException("JWT subject is not a UUID: '$subject'") }
    }
}