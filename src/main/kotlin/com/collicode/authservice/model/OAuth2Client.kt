package com.collicode.authservice.model

import org.springframework.data.annotation.Id
import org.springframework.data.relational.core.mapping.Table

@Table("oauth2_clients")
data class OAuth2Client(
    @Id val recordId: Long? = null,
    val clientId: String,
    val clientSecret: String,
    val clientName: String,
    val redirectUris: String, // JSON array
    val scopes: String, // JSON array
    val enabled: Boolean = true
)