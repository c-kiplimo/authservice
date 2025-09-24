package com.collicode.authservice.repository

import com.collicode.authservice.model.UserRole
import org.springframework.data.r2dbc.repository.Query
import org.springframework.data.repository.reactive.ReactiveCrudRepository
import reactor.core.publisher.Flux

interface UserRoleRepository : ReactiveCrudRepository<UserRole, Long> {
    @Query("SELECT r.name FROM roles r JOIN user_roles ur ON r.id = ur.role_id WHERE ur.user_id = :userId")
    fun findRoleNamesByUserId(userId: Long): Flux<String>

    fun findByUserId(userId: Long): Flux<UserRole>
}