package de.thm.mni.server.attachment.persistence

import java.util.UUID

interface AttachmentMetaProjection {
    val id: UUID
    val fileName: String
    val mediaType: String
    val size: Long
    val mailId: UUID
}