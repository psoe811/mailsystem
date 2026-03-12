package de.thm.mni.server.common.init

import de.thm.mni.server.user.persistence.User
import de.thm.mni.server.user.persistence.UserRepository
import org.springframework.boot.CommandLineRunner
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Component

@Component
class SampleDataLoader(
    private val userRepository: UserRepository,
    private val passwordEncoder: PasswordEncoder
) : CommandLineRunner {

    override fun run(vararg args: String?) {

        // nur ausführen wenn keine User existieren
        if (userRepository.count() > 0) return

        val pierre = User(
            email = "pierre@test.de",
            passwordHash = passwordEncoder.encode("test123")
        )

        val simon = User(
            email = "simon@test.de",
            passwordHash = passwordEncoder.encode("test123")
        )

        val oyono = User(
            email = "oyono@test.de",
            passwordHash = passwordEncoder.encode("test123")
        )

        val essam = User(
            email = "essam@test.de",
            passwordHash = passwordEncoder.encode("test123")
        )

        userRepository.save(pierre)
        userRepository.save(simon)
        userRepository.save(oyono)
        userRepository.save(essam)
    }
}