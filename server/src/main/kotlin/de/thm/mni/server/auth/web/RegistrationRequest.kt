package de.thm.mni.server.auth.web

import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank

data class RegistrationRequest(
    @field:Email val email: String,
    @field:NotBlank val password: String,
)