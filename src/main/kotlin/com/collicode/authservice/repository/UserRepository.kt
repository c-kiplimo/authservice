package com.collicode.authservice.repository

import com.collicode.authservice.model.User
import org.springframework.data.r2dbc.repository.Query
import org.springframework.data.repository.reactive.ReactiveCrudRepository
import reactor.core.publisher.Mono

interface UserRepository : ReactiveCrudRepository<User, Long> {
    fun findByEmail(email: String): Mono<User>
    fun existsByEmail(email: String): Mono<Boolean>

    @Query("SELECT u.* FROM users u WHERE u.email = :email AND u.enabled = true")
    fun findActiveByEmail(email: String): Mono<User>
}