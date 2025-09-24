// config/security/SecurityConfig.kt
package com.collicode.authservice.config.oauth2

import com.collicode.authservice.service.CustomReactiveUserDetailsService
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpStatus
import org.springframework.security.authentication.ReactiveAuthenticationManager
import org.springframework.security.authentication.UserDetailsRepositoryReactiveAuthenticationManager
import org.springframework.security.config.annotation.method.configuration.EnableReactiveMethodSecurity
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity
import org.springframework.security.config.web.server.ServerHttpSecurity
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.security.web.server.SecurityWebFilterChain
import org.springframework.security.web.server.context.WebSessionServerSecurityContextRepository
import reactor.core.publisher.Mono
import java.net.URI

@Configuration
@EnableWebFluxSecurity
@EnableReactiveMethodSecurity
class SecurityConfig {

    @Bean
    fun securityWebFilterChain(http: ServerHttpSecurity): SecurityWebFilterChain {
        return http
            .csrf { it.disable() }
            .authorizeExchange { exchanges ->
                exchanges
                    .pathMatchers(
                        "/",
                        "/auth/**",
                        "/oauth2/**",
                        "/login/**",
                        "/actuator/health",
                        "/actuator/info",
                        "/.well-known/**"
                    ).permitAll()
                    .anyExchange().authenticated()
            }
            .formLogin { formLogin ->
                formLogin
                    .loginPage("/auth/login")
                    .authenticationSuccessHandler { webFilterExchange, _ ->
                        val response = webFilterExchange.exchange.response
                        response.statusCode = HttpStatus.SEE_OTHER
                        response.headers.location = URI.create("/dashboard")
                        Mono.empty()
                    }
            }
            .logout { logout ->
                logout
                    .logoutUrl("/auth/logout")
                    .logoutSuccessHandler { webFilterExchange, _ ->
                        webFilterExchange.exchange.session.flatMap { session ->
                            session.attributes.clear()
                            session.changeSessionId()
                        }.then(
                            Mono.fromRunnable {
                                val response = webFilterExchange.exchange.response
                                response.statusCode = HttpStatus.SEE_OTHER
                                response.headers.location = URI.create("/auth/login?logout")
                            }
                        )
                    }
            }
            .oauth2Login { oauth2Login ->
                oauth2Login
                    .authenticationSuccessHandler { webFilterExchange, _ ->
                        val response = webFilterExchange.exchange.response
                        response.statusCode = HttpStatus.SEE_OTHER
                        response.headers.location = URI.create("/dashboard")
                        Mono.empty()
                    }
            }
            .securityContextRepository(securityContextRepository())
            .build()
    }

    @Bean
    fun authenticationManager(
        userDetailsService: CustomReactiveUserDetailsService,
        passwordEncoder: PasswordEncoder
    ): ReactiveAuthenticationManager {
        val authenticationManager = UserDetailsRepositoryReactiveAuthenticationManager(userDetailsService)
        authenticationManager.setPasswordEncoder(passwordEncoder)
        return authenticationManager
    }

    @Bean
    fun passwordEncoder(): PasswordEncoder {
        return BCryptPasswordEncoder()
    }

    @Bean
    fun securityContextRepository(): WebSessionServerSecurityContextRepository {
        // Stores SecurityContext in WebSession (backed by Spring Session if configured)
        return WebSessionServerSecurityContextRepository()
    }
}
