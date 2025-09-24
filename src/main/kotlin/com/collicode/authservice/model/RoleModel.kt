package com.collicode.authservice.model

import org.springframework.data.annotation.Id
import org.springframework.data.relational.core.mapping.Table

@Table("roles")
data class Role(
    @Id val recordId: Long? = null,
    val name: String,
    val description: String
)

@Table("user_roles")
data class UserRole(
    @Id val recordId: Long? = null,
    val userId: Long,
    val roleId: Long
)