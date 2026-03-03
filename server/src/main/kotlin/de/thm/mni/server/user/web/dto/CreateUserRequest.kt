package de.thm.mni.server.user.web.dto

data class CreateUserRequest(
    val email: String,
    val password: String
)