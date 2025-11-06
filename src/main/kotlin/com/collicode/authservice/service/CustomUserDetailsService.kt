package com.collicode.authservice.service

import com.collicode.authservice.domain.CustomUserDetails
import com.collicode.authservice.model.User
import com.collicode.authservice.repository.UserRepository
import com.collicode.authservice.repository.UserRoleRepository
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.userdetails.ReactiveUserDetailsService
import org.springframework.security.core.userdetails.UserDetails
import org.springframework.security.core.userdetails.UsernameNotFoundException
import org.springframework.stereotype.Service
import reactor.core.publisher.Mono
import java.util.*

@Service
class CustomReactiveUserDetailsService(
    private val userRepository: UserRepository,
    private val userRoleRepository: UserRoleRepository
) : ReactiveUserDetailsService {

    override fun findByUsername(username: String): Mono<UserDetails> {
        return userRepository.findActiveByEmail(username)
            .flatMap { user ->
                if (user.recordId == null) {
                    Mono.error(UsernameNotFoundException("User ID is null for: $username"))
                } else {
                    userRoleRepository.findRoleNamesByUserId(user.recordId)
                        .collectList()
                        .map { roleNames ->
                            createUserDetails(user, roleNames)
                        }
                }
            }
            .switchIfEmpty(
                Mono.error(UsernameNotFoundException("User not found: $username"))
            )
    }

    private fun createUserDetails(user: User, roleNames: List<String>): UserDetails {
        val authorities = roleNames.map { roleName ->
            SimpleGrantedAuthority("ROLE_${roleName.uppercase(Locale.getDefault())}")
        }.toMutableList()

        // Add default USER role if not present
        if (authorities.none { it.authority == "ROLE_USER" }) {
            authorities.add(SimpleGrantedAuthority("ROLE_USER"))
        }

        return CustomUserDetails.create(
            userId = user.recordId ?: throw IllegalStateException("User ID cannot be null"),
            username = user.email,
            password = user.password ?: "",
            enabled = user.enabled,
            accountNonLocked = !user.locked,
            authorities = authorities
        )
    }
}