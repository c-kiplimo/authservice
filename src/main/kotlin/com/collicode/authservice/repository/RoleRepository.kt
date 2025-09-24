package com.collicode.authservice.repository


import com.collicode.authservice.model.Role
import org.springframework.data.repository.reactive.ReactiveCrudRepository
import reactor.core.publisher.Mono

interface RoleRepository : ReactiveCrudRepository<Role, Long> {
    fun findByName(name: String): Mono<Role>
}
