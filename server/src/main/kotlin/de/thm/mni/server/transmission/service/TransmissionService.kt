package de.thm.mni.server.transmission.service

import de.thm.mni.server.mail.persistence.Mail

interface TransmissionService {
    fun deliver(sentMail: Mail)
}