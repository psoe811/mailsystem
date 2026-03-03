package de.thm.mni.server.user.web.dto

import java.util.UUID

data class UserResponse(
    val id: UUID,
    val email: String
)