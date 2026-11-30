package de.thm.mni.server.user.web

import de.thm.mni.server.user.service.UserService
import de.thm.mni.server.user.web.dto.CreateUserRequest
import de.thm.mni.server.user.web.dto.UserResponse
import org.springframework.web.bind.annotation.*
import java.util.UUID

@RestController
@RequestMapping("/users")
class UserController(
    private val userService: UserService
) {

    @PostMapping
    fun createUser(@RequestBody request: CreateUserRequest): UserResponse {
        val user = userService.createUser(
            email = request.email,
            password = request.password
        )

        return UserResponse(
            id = user.id!!,
            email = user.email
        )
    }

    @GetMapping("/{id}")
    fun getUser(@PathVariable id: UUID): UserResponse? {
        val user = userService.getUser(id) ?: return null

        return UserResponse(
            id = user.id!!,
            email = user.email
        )
    }
}
