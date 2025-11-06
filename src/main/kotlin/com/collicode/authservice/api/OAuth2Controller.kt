package com.collicode.authservice.api

import com.collicode.common.api.successApiResponse
import com.collicode.common.dto.APIResponse
import com.collicode.common.util.AuditInfo
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.core.oidc.user.OidcUser
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import reactor.core.publisher.Mono

@RestController
@RequestMapping("/oauth2")
class OAuth2Controller {

    @GetMapping("/userinfo")
    fun userInfo(
        @AuthenticationPrincipal oidcUser: OidcUser,
        auditInfo: AuditInfo
    ): Mono<ResponseEntity<APIResponse>> {
        val userInfo = object {
            val sub = oidcUser.subject
            val name = oidcUser.fullName
            val email = oidcUser.email
            val emailVerified = oidcUser.emailVerified
            val picture = oidcUser.picture
        }

        return Mono.just(
            ResponseEntity.ok(successApiResponse(auditInfo, userInfo))
        )
    }

    @GetMapping("/authorize")
    fun authorizationEndpoint(auditInfo: AuditInfo): Mono<ResponseEntity<APIResponse>> {
        return Mono.just(
            ResponseEntity.ok(successApiResponse(auditInfo, "OAuth2 authorization endpoint"))
        )
    }
}