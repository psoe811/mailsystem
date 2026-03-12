package de.thm.mni.server.auth.web

import de.thm.mni.server.auth.service.JwtService
import de.thm.mni.server.user.service.UserService
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.web.bind.annotation.*
import org.springframework.web.server.ResponseStatusException

private const val INVALID_CREDENTIALS = "E-Mail oder Passwort ist ungültig."
private const val EMAIL_ALREADY_EXISTS = "Diese E-Mail-Adresse ist bereits registriert."

@RestController
class AuthController(
    private val userService: UserService,
    private val jwtService: JwtService,
    private val encoder: PasswordEncoder
) {

    @PostMapping("/register")
    fun register(@RequestBody @Valid registration: RegistrationRequest) {
        val exists = userService.findByEmail(registration.email)
        if (exists != null) {
            throw ResponseStatusException(HttpStatus.CONFLICT, EMAIL_ALREADY_EXISTS)
        }

        // clean: userService speichert passwordHash
        userService.createUser(registration.email, registration.password)
    }

    @PostMapping("/login")
    fun login(@RequestBody @Valid login: LoginRequest): TokenResponse {
        val user = userService.findByEmail(login.email)
            ?.takeIf { encoder.matches(login.password, it.passwordHash) }
            ?: throw ResponseStatusException(HttpStatus.UNAUTHORIZED, INVALID_CREDENTIALS)

        val subject = user.id?.toString() ?: throw IllegalStateException("Der Benutzer hat keine ID.")
        return TokenResponse(jwtService.createToken(subject, user.email))
    }
}