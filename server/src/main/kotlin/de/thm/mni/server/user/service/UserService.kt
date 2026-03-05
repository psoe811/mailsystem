package de.thm.mni.server.user.service

import de.thm.mni.server.user.persistence.User
import de.thm.mni.server.user.persistence.UserRepository
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import java.util.UUID

@Service
class UserService(
    private val userRepository: UserRepository,
    private val encoder: PasswordEncoder
) {

    fun createUser(email: String, password: String): User {
        val user = User(
            email = email,
            passwordHash = encoder.encode(password)
        )
        return userRepository.save(user)
    }

    fun getUser(id: UUID): User? {
        return userRepository.findById(id).orElse(null)
    }

    fun findByEmail(email: String): User? {
        return userRepository.findByEmail(email)
    }
}