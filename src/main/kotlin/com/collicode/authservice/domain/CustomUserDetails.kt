package com.collicode.authservice.domain


import org.springframework.security.core.GrantedAuthority
import org.springframework.security.core.userdetails.UserDetails

/**
 * Custom UserDetails implementation that includes userId
 */
class CustomUserDetails(
    val userId: Long,
    private val username: String,
    private val password: String,
    private val enabled: Boolean,
    private val accountNonExpired: Boolean,
    private val credentialsNonExpired: Boolean,
    private val accountNonLocked: Boolean,
    private val authorities: Collection<GrantedAuthority>
) : UserDetails {

    override fun getAuthorities(): Collection<GrantedAuthority> = authorities

    override fun getPassword(): String = password

    override fun getUsername(): String = username

    override fun isAccountNonExpired(): Boolean = accountNonExpired

    override fun isAccountNonLocked(): Boolean = accountNonLocked

    override fun isCredentialsNonExpired(): Boolean = credentialsNonExpired

    override fun isEnabled(): Boolean = enabled

    companion object {
        fun create(
            userId: Long,
            username: String,
            password: String,
            enabled: Boolean,
            accountNonLocked: Boolean,
            authorities: Collection<GrantedAuthority>
        ): CustomUserDetails {
            return CustomUserDetails(
                userId = userId,
                username = username,
                password = password,
                enabled = enabled,
                accountNonExpired = true,
                credentialsNonExpired = true,
                accountNonLocked = accountNonLocked,
                authorities = authorities
            )
        }
    }
}