package de.thm.mni.server.common.web

import java.time.OffsetDateTime

data class ApiError(
    val timestamp: OffsetDateTime = OffsetDateTime.now(),
    val status: Int,
    val error: String,
    val message: String?,
    val path: String,
    val validationErrors: List<ValidationError> = emptyList()
)

data class ValidationError(
    val field: String,
    val message: String?
)