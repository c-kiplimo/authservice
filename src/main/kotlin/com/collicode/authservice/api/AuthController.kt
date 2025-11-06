package com.collicode.authservice.api

import com.collicode.authservice.domain.CustomUserDetails
import com.collicode.authservice.dto.LoginRequest
import com.collicode.authservice.dto.RegisterRequest
import com.collicode.authservice.service.SessionManagementService
import com.collicode.authservice.service.UserService
import com.collicode.common.api.failedApiResponse
import com.collicode.common.api.successApiResponse
import com.collicode.common.dto.APIResponse
import com.collicode.common.util.AuditInfo
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.http.server.reactive.ServerHttpRequest
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.*
import reactor.core.publisher.Mono
import java.security.Principal

@RestController
@RequestMapping("/api/v1/auth")
class AuthController(
    private val userService: UserService,
    private val sessionManagementService: SessionManagementService
) {

    @PostMapping("/register")
    fun register(
        @Valid @RequestBody request: RegisterRequest,
        auditInfo: AuditInfo
    ): Mono<ResponseEntity<APIResponse>> {
        return userService.register(request)
            .map { user ->
                ResponseEntity.status(HttpStatus.CREATED)
                    .body(successApiResponse(auditInfo, user))
            }
            .onErrorResume { error ->
                Mono.just(
                    ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(failedApiResponse(auditInfo, error.message ?: "Registration failed"))
                )
            }
    }

    @PostMapping("/login")
    fun login(
        @Valid @RequestBody request: LoginRequest,
        serverRequest: ServerHttpRequest,
        auditInfo: AuditInfo
    ): Mono<ResponseEntity<APIResponse>> {
        return userService.authenticate(request.email, request.password)
            .flatMap { user ->
                val ipAddress = serverRequest.remoteAddress?.address?.hostAddress ?: "unknown"
                val userAgent = serverRequest.headers.getFirst("User-Agent") ?: "unknown"

                Mono.just(
                    ResponseEntity.ok(successApiResponse(auditInfo, user))
                )
            }
            .onErrorResume { error ->
                Mono.just(
                    ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(failedApiResponse(auditInfo, error.message ?: "Login failed"))
                )
            }
    }

    @PostMapping("/logout")
    fun logout(
        authentication: Authentication?,
        auditInfo: AuditInfo
    ): Mono<ResponseEntity<APIResponse>> {
        return if (authentication?.isAuthenticated == true) {
            Mono.just(ResponseEntity.ok(successApiResponse(auditInfo, "Logged out successfully")))
        } else {
            Mono.just(
                ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(failedApiResponse(auditInfo, "Not authenticated"))
            )
        }
    }

    @GetMapping("/sessions")
    fun getUserSessions(
        authentication: Authentication?,
        auditInfo: AuditInfo
    ): Mono<ResponseEntity<APIResponse>> {
        return if (authentication?.isAuthenticated != true) {
            Mono.just(
                ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(failedApiResponse(auditInfo, "Not authenticated"))
            )
        } else {
            try {
                val userId = extractUserIdFromAuthentication(authentication)
                sessionManagementService.getUserSessions(userId)
                    .collectList()
                    .map { sessions ->
                        ResponseEntity.ok(successApiResponse(auditInfo, sessions))
                    }
                    .onErrorResume { error ->
                        Mono.just(
                            ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                                .body(failedApiResponse(auditInfo, error.message ?: "Failed to retrieve sessions"))
                        )
                    }
            } catch (e: Exception) {
                Mono.just(
                    ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                        .body(failedApiResponse(auditInfo, e.message ?: "Failed to extract user information"))
                )
            }
        }
    }

    @DeleteMapping("/sessions/{sessionId}")
    fun invalidateSession(
        @PathVariable sessionId: String,
        authentication: Authentication?,
        auditInfo: AuditInfo
    ): Mono<ResponseEntity<APIResponse>> {
        return if (authentication?.isAuthenticated != true) {
            Mono.just(
                ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(failedApiResponse(auditInfo, "Not authenticated"))
            )
        } else {
            try {
                val userId = extractUserIdFromAuthentication(authentication)
                sessionManagementService.invalidateSession(sessionId, userId)
                    .map { success ->
                        if (success) {
                            ResponseEntity.ok(successApiResponse(auditInfo, "Session invalidated"))
                        } else {
                            ResponseEntity.status(HttpStatus.NOT_FOUND)
                                .body(failedApiResponse(auditInfo, "Session not found"))
                        }
                    }
                    .onErrorResume { error ->
                        Mono.just(
                            ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                                .body(failedApiResponse(auditInfo, error.message ?: "Failed to invalidate session"))
                        )
                    }
            } catch (e: Exception) {
                Mono.just(
                    ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                        .body(failedApiResponse(auditInfo, e.message ?: "Failed to extract user information"))
                )
            }
        }
    }

    @GetMapping("/me")
    fun getCurrentUser(
        principal: Principal?,
        authentication: Authentication?,
        auditInfo: AuditInfo
    ): Mono<ResponseEntity<APIResponse>> {
        return if (principal == null || authentication?.isAuthenticated != true) {
            Mono.just(
                ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(failedApiResponse(auditInfo, "Not authenticated"))
            )
        } else {
            try {
                val userId = extractUserIdFromAuthentication(authentication)
                val userInfo = object {
                    val id = userId
                    val name = principal.name
                    val authenticated = authentication.isAuthenticated
                    val authorities = authentication.authorities.map { it.authority }
                }

                Mono.just(
                    ResponseEntity.ok(successApiResponse(auditInfo, userInfo))
                )
            } catch (e: Exception) {
                Mono.just(
                    ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                        .body(failedApiResponse(auditInfo, e.message ?: "Failed to retrieve user information"))
                )
            }
        }
    }

    /**
     * Extract user ID from Authentication object.
     * This method works with our CustomUserDetails implementation.
     *
     * @param authentication The Spring Security Authentication object
     * @return The user ID from CustomUserDetails
     * @throws IllegalStateException if authentication type is not supported or principal type is unknown
     */
    private fun extractUserIdFromAuthentication(authentication: Authentication): Long {
        return when (authentication) {
            is UsernamePasswordAuthenticationToken -> {
                when (val principal = authentication.principal) {
                    is CustomUserDetails -> {
                        principal.userId
                    }

                    else -> {
                        throw IllegalStateException(
                            "Unsupported principal type: ${principal?.javaClass?.name}. Expected CustomUserDetails."
                        )
                    }
                }
            }

            else -> {
                throw IllegalStateException(
                    "Unsupported authentication type: ${authentication.javaClass.name}. Expected UsernamePasswordAuthenticationToken."
                )
            }
        }
    }
}