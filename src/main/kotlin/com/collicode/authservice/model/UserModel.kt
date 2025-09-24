package com.collicode.authservice.model

import org.springframework.data.annotation.Id
import org.springframework.data.relational.core.mapping.Table
import java.time.Instant

@Table("users")
data class User(
    @Id val recordId: Long? = null,
    val email: String,
    val phone: String? = null,
    val password: String? = null,
    val firstName: String,
    val lastName: String,
    val enabled: Boolean = true,
    val locked: Boolean = false,
    val emailVerified: Boolean = false,
    val phoneVerified: Boolean = false,
    val twoFactorEnabled: Boolean = false,
    val twoFactorSecret: String? = null,
    val createdAt: Instant = Instant.now(),
    val updatedAt: Instant = Instant.now(),
    val lastLoginAt: Instant? = null
)

data class UserSession(
    val sessionId: String,
    val userId: Long,
    val email: String,
    val ipAddress: String,
    val userAgent: String,
    val loginTime: Instant,
    val lastAccessTime: Instant,
    val expiresAt: Instant,
    val active: Boolean = true
)

