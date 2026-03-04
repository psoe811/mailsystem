package de.thm.mni.server.attachment.web.dto

import java.util.UUID

data class AttachmentResponse(
    val id: UUID,
    val mailId: UUID,
    val fileName: String,
    val mediaType: String,
    val size: Long
)