package com.collicode.authservice.service


import com.collicode.authservice.model.User
import com.collicode.authservice.repository.UserRepository
import com.collicode.authservice.repository.UserRoleRepository
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.userdetails.ReactiveUserDetailsService
import org.springframework.security.core.userdetails.UserDetails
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
                userRoleRepository.findRoleNamesByUserId(user.recordId!!)
                    .collectList()
                    .map { roleNames ->
                        createUserDetails(user, roleNames)
                    }
            }
            .switchIfEmpty(Mono.error(UsernameNotFoundException("User not found: $username")))
    }

    private fun createUserDetails(user: User, roleNames: List<String>): UserDetails {
        val authorities = roleNames.map { roleName ->
            SimpleGrantedAuthority("ROLE_${roleName.uppercase(Locale.getDefault())}")
        } + SimpleGrantedAuthority("ROLE_USER")

        return org.springframework.security.core.userdetails.User(
            user.email,
            user.password,
            user.enabled,
            true,
            true,
            !user.locked,
            authorities
        )
    }
}

class UsernameNotFoundException(message: String) : RuntimeException(message)