package de.thm.mni.server.auth.security

import de.thm.mni.server.auth.service.JwtService
import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.stereotype.Component
import org.springframework.web.filter.OncePerRequestFilter

@Component
class JwtAuthFilter(private val jwtService: JwtService) : OncePerRequestFilter() {

    override fun doFilterInternal(
        req: HttpServletRequest,
        res: HttpServletResponse,
        filterChain: FilterChain
    ) {
        JWTAuthenticationFactory.create(req, jwtService)?.let {
            SecurityContextHolder.getContext().authentication = it
        }
        filterChain.doFilter(req, res)
    }
}