package com.collicode.authservice.api


import com.collicode.authservice.util.ApiResponse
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
    fun userInfo(@AuthenticationPrincipal oidcUser: OidcUser): Mono<ResponseEntity<ApiResponse>> {
        return Mono.just(
            ResponseEntity.ok(
                ApiResponse.success(
                    "User info", mapOf(
                        "sub" to oidcUser.subject,
                        "name" to oidcUser.fullName,
                        "email" to oidcUser.email,
                        "emailVerified" to oidcUser.emailVerified,
                        "picture" to oidcUser.picture
                    )
                )
            )
        )
    }

    @GetMapping("/authorize")
    fun authorizationEndpoint(): Mono<ResponseEntity<ApiResponse>> {
        return Mono.just(ResponseEntity.ok(ApiResponse.success("OAuth2 authorization endpoint")))
    }
}