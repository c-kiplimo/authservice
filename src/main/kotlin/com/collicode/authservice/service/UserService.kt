package com.collicode.authservice.service


import com.collicode.authservice.dto.RegisterRequest
import com.collicode.authservice.model.User
import com.collicode.authservice.repository.UserRepository
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import reactor.core.publisher.Mono

@Service
class UserService(
    private val userRepository: UserRepository,
    private val passwordEncoder: PasswordEncoder
) {

    @Transactional
    fun register(request: RegisterRequest): Mono<User> {
        return userRepository.existsByEmail(request.email)
            .flatMap { exists ->
                if (exists) {
                    Mono.error(EmailAlreadyExistsException("Email already registered"))
                } else {
                    val user = User(
                        email = request.email,
                        password = passwordEncoder.encode(request.password),
                        firstName = request.firstName,
                        lastName = request.lastName
                    )
                    userRepository.save(user)
                }
            }
    }

    fun authenticate(email: String, password: String): Mono<User> {
        return userRepository.findActiveByEmail(email)
            .filter { user -> passwordEncoder.matches(password, user.password) }
            .switchIfEmpty(Mono.error(InvalidCredentialsException("Invalid credentials")))
    }

    fun findByEmail(email: String): Mono<User> {
        return userRepository.findByEmail(email)
    }
}

class EmailAlreadyExistsException(message: String) : RuntimeException(message)
class InvalidCredentialsException(message: String) : RuntimeException(message)