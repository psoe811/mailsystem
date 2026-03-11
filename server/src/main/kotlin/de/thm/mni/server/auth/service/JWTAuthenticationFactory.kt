package de.thm.mni.server.auth.security

import de.thm.mni.server.auth.service.JwtService
import jakarta.servlet.http.HttpServletRequest
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.Authentication
import org.springframework.security.core.userdetails.User
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource

const val AUTHORIZATION_HEADER = "Authorization"
const val BEARER_PREFIX = "Bearer "
const val ROLES_CLAIM = "roles"

object JWTAuthenticationFactory {

    fun create(request: HttpServletRequest, jwtService: JwtService): Authentication? {
        val token = request.getHeader(AUTHORIZATION_HEADER)
            ?.takeIf { it.startsWith(BEARER_PREFIX) }
            ?.removePrefix(BEARER_PREFIX)
            ?: return null

        println("JWT FACTORY request: ${request.method} ${request.requestURI}")
        println("JWT FACTORY token present: true")

        val jwt = try {
            jwtService.validate(token)
        } catch (ex: Exception) {
            println("JWT FACTORY validation failed: ${ex.message}")
            return null
        }

        println("JWT FACTORY subject: ${jwt.subject}")

        val roles = jwt.getClaim(ROLES_CLAIM)?.asArray(String::class.java) ?: arrayOf("USER")

        val userDetails = User.builder()
            .username(jwt.subject)
            .password("")
            .roles(*roles)
            .build()

        return UsernamePasswordAuthenticationToken(userDetails, null, userDetails.authorities).apply {
            details = WebAuthenticationDetailsSource().buildDetails(request)
        }
    }
}