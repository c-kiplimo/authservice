package com.collicode.authservice.service

import com.collicode.authservice.model.UserSession
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.data.redis.core.ReactiveRedisTemplate
import org.springframework.session.data.redis.ReactiveRedisIndexedSessionRepository
import org.springframework.stereotype.Service
import reactor.core.publisher.Flux
import reactor.core.publisher.Mono
import java.time.Duration
import java.time.Instant

@Service
class SessionManagementService(
    private val sessionRepository: ReactiveRedisIndexedSessionRepository,
    private val redisTemplate: ReactiveRedisTemplate<String, UserSession>,

    @Qualifier("keyEventsRedisTemplate") // 👈 explicitly specify which String-based RedisTemplate
    private val stringRedisTemplate: ReactiveRedisTemplate<String, String>
) {
    companion object {
        private const val USER_SESSIONS_KEY = "user:sessions:"
        private const val ACTIVE_SESSIONS_KEY = "sessions:active"
    }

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
            expiresAt = Instant.now().plusSeconds(1800)
        )

        val saveSession = redisTemplate.opsForValue()
            .set("$USER_SESSIONS_KEY$userId:$sessionId", session, Duration.ofMinutes(30))

        val addActiveSession = stringRedisTemplate.opsForSet()
            .add(ACTIVE_SESSIONS_KEY, sessionId)

        return saveSession.then(addActiveSession).thenReturn(session)
    }

    fun getUserSessions(userId: Long): Flux<UserSession> =
        redisTemplate.keys("$USER_SESSIONS_KEY$userId:*")
            .flatMap { redisTemplate.opsForValue().get(it) }

    fun getActiveSessionCount(): Mono<Long> =
        stringRedisTemplate.opsForSet().size(ACTIVE_SESSIONS_KEY)

    fun invalidateSession(sessionId: String, userId: Long): Mono<Boolean> =
        redisTemplate.delete("$USER_SESSIONS_KEY$userId:$sessionId")
            .then(stringRedisTemplate.opsForSet().remove(ACTIVE_SESSIONS_KEY, sessionId))
            .then(sessionRepository.deleteById(sessionId))
            .thenReturn(true)
}
