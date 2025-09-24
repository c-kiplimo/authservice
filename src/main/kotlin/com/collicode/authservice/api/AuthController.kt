package com.collicode.authservice.api

import com.collicode.authservice.dto.LoginRequest
import com.collicode.authservice.dto.RegisterRequest
import com.collicode.authservice.service.SessionManagementService
import com.collicode.authservice.service.UserService
import com.collicode.authservice.util.ApiResponse
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.http.server.reactive.ServerHttpRequest
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.*
import reactor.core.publisher.Mono
import java.security.Principal

@RestController
@RequestMapping("/auth")
class AuthController(
    private val userService: UserService,
    private val sessionManagementService: SessionManagementService
) {

    @PostMapping("/register")
    fun register(@Valid @RequestBody request: RegisterRequest): Mono<ResponseEntity<ApiResponse>> {
        return userService.register(request)
            .map { user ->
                ResponseEntity.status(HttpStatus.CREATED).body(
                    ApiResponse.success("User registered successfully", mapOf("userId" to user.id))
                )
            }
            .onErrorResume { error ->
                Mono.just(ResponseEntity.badRequest().body(ApiResponse.error(error.message ?: "Registration failed")))
            }
    }

    @PostMapping("/login")
    fun login(
        @Valid @RequestBody request: LoginRequest,
        serverRequest: ServerHttpRequest
    ): Mono<ResponseEntity<ApiResponse>> {
        return userService.authenticate(request.email, request.password)
            .flatMap { user ->
                // Extract client info for session tracking
                val ipAddress = serverRequest.remoteAddress?.address?.hostAddress ?: "unknown"
                val userAgent = serverRequest.headers.getFirst("User-Agent") ?: "unknown"

                // Session will be created automatically by Spring Security
                Mono.just(
                    ResponseEntity.ok(
                        ApiResponse.success(
                            "Login successful", mapOf(
                                "userId" to user.recordId,
                                "email" to user.email
                            )
                        )
                    )
                )
            }
            .onErrorResume { error ->
                Mono.just(ResponseEntity.badRequest().body(ApiResponse.error(error.message ?: "Login failed")))
            }
    }

    @PostMapping("/logout")
    fun logout(principal: Principal, authentication: Authentication): Mono<ResponseEntity<ApiResponse>> {
        return if (authentication.isAuthenticated) {
            // Session will be invalidated by Spring Security logout handler
            Mono.just(ResponseEntity.ok(ApiResponse.success("Logged out successfully")))
        } else {
            Mono.just(ResponseEntity.badRequest().body(ApiResponse.error("Not authenticated")))
        }
    }

    @GetMapping("/sessions")
    fun getUserSessions(principal: Principal): Mono<ResponseEntity<ApiResponse>> {
        // In a real implementation, you'd extract user ID from principal
        return sessionManagementService.getUserSessions(1L) // Mock user ID
            .collectList()
            .map { sessions ->
                ResponseEntity.ok(ApiResponse.success("User sessions retrieved", sessions))
            }
    }

    @DeleteMapping("/sessions/{sessionId}")
    fun invalidateSession(
        @PathVariable sessionId: String,
        principal: Principal
    ): Mono<ResponseEntity<ApiResponse>> {
        return sessionManagementService.invalidateSession(sessionId, 1L) // Mock user ID
            .map { success ->
                if (success) {
                    ResponseEntity.ok(ApiResponse.success("Session invalidated"))
                } else {
                    ResponseEntity.status(HttpStatus.NOT_FOUND).body(ApiResponse.error("Session not found"))
                }
            }
    }

    @GetMapping("/me")
    fun getCurrentUser(principal: Principal, authentication: Authentication): Mono<ResponseEntity<ApiResponse>> {
        return Mono.just(
            ResponseEntity.ok(
                ApiResponse.success(
                    "Current user info", mapOf(
                        "name" to principal.name,
                        "authenticated" to authentication.isAuthenticated,
                        "authorities" to authentication.authorities.map { it.authority }
                    ))))
    }
}