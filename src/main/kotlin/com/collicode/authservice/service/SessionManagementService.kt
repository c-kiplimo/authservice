package com.collicode.authservice.service

import com.collicode.authservice.model.UserSession
import org.springframework.data.redis.core.ReactiveRedisTemplate
import org.springframework.data.redis.serializer.RedisSerializationContext
import org.springframework.data.redis.serializer.StringRedisSerializer
import org.springframework.session.data.redis.ReactiveRedisSessionRepository
import org.springframework.stereotype.Service
import reactor.core.publisher.Flux
import reactor.core.publisher.Mono
import java.time.Duration
import java.time.Instant

@Service
class SessionManagementService(
    private val sessionRepository: ReactiveRedisSessionRepository,
    private val redisTemplate: ReactiveRedisTemplate<String, UserSession>
) {

    companion object {
        private const val USER_SESSIONS_KEY = "user:sessions:"
        private const val ACTIVE_SESSIONS_KEY = "sessions:active"
    }

    // 👇 derive a string-based opsForSet from the same template
    private val stringSetOps = redisTemplate.opsForSet(
        RedisSerializationContext
            .newSerializationContext<String, String>(StringRedisSerializer())
            .value(StringRedisSerializer())
            .build()
    )

    fun createUserSession(
        sessionId: String,
        userId: Long,
        email: String,
        ipAddress: String,
        userAgent: String
    ): Mono<UserSession> {
        val session = UserSession(
            sessionId = sessionId,
            userId = userId,
            email = email,
            ipAddress = ipAddress,
            userAgent = userAgent,
            loginTime = Instant.now(),
            lastAccessTime = Instant.now(),
            expiresAt = Instant.now().plusSeconds(1800) // 30 minutes
        )

        return redisTemplate.opsForValue()
            .set("$USER_SESSIONS_KEY$userId:$sessionId", session, Duration.ofMinutes(30))
            .then(stringSetOps.add(ACTIVE_SESSIONS_KEY, sessionId))
            .thenReturn(session)
    }

    fun getUserSessions(userId: Long): Flux<UserSession> {
        return redisTemplate.keys("$USER_SESSIONS_KEY$userId:*")
            .flatMap { key -> redisTemplate.opsForValue().get(key) }
    }

    fun getActiveSessionCount(): Mono<Long> {
        return stringSetOps.size(ACTIVE_SESSIONS_KEY)
    }

    fun invalidateSession(sessionId: String, userId: Long): Mono<Boolean> {
        return redisTemplate.delete("$USER_SESSIONS_KEY$userId:$sessionId")
            .then(stringSetOps.remove(ACTIVE_SESSIONS_KEY, sessionId))
            .then(sessionRepository.deleteById(sessionId))
            .thenReturn(true)
    }

    fun invalidateAllUserSessions(userId: Long): Mono<Long> {
        return redisTemplate.keys("$USER_SESSIONS_KEY$userId:*")
            .collectList()
            .flatMap { keys ->
                if (keys.isNotEmpty()) {
                    val sessionIds = keys.map { it.substringAfterLast(":") }.toTypedArray()
                    stringSetOps.remove(ACTIVE_SESSIONS_KEY, *sessionIds)
                        .then(redisTemplate.delete(Flux.fromIterable(keys)))
                        .thenReturn(keys.size.toLong())
                } else {
                    Mono.just(0L)
                }
            }
    }


    fun updateSessionAccessTime(sessionId: String, userId: Long): Mono<Boolean> {
        val key = "$USER_SESSIONS_KEY$userId:$sessionId"
        return redisTemplate.opsForValue().get(key)
            .flatMap { session ->
                val updatedSession = session.copy(lastAccessTime = Instant.now())
                redisTemplate.opsForValue().set(key, updatedSession, Duration.ofMinutes(30))
            }
            .defaultIfEmpty(false)
    }
}
