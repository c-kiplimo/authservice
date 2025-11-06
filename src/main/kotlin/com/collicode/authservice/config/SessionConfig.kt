package com.collicode.authservice.config

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.data.redis.connection.ReactiveRedisConnectionFactory
import org.springframework.data.redis.core.ReactiveRedisOperations
import org.springframework.data.redis.core.ReactiveRedisTemplate
import org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer
import org.springframework.data.redis.serializer.RedisSerializationContext
import org.springframework.data.redis.serializer.StringRedisSerializer
import org.springframework.session.MapSession
import org.springframework.session.data.redis.ReactiveRedisIndexedSessionRepository
import org.springframework.session.data.redis.config.annotation.web.server.EnableRedisWebSession
import java.time.Duration

@Configuration
@EnableRedisWebSession(
    maxInactiveIntervalInSeconds = 1800,
    redisNamespace = "spring:session:oauth2"
)
class SessionConfig {

    @Bean
    fun sessionRedisOperations(factory: ReactiveRedisConnectionFactory): ReactiveRedisOperations<String, Any> {
        val keySerializer = StringRedisSerializer()
        val valueSerializer = Jackson2JsonRedisSerializer(MapSession::class.java)

        val contextMapSession = RedisSerializationContext
            .newSerializationContext<String, MapSession>(keySerializer)
            .value(valueSerializer)
            .hashKey(keySerializer)
            .hashValue(valueSerializer)
            .build()

        @Suppress("UNCHECKED_CAST")
        val contextAny = contextMapSession as RedisSerializationContext<String, Any>

        return ReactiveRedisTemplate(factory, contextAny)
    }

    @Bean
    fun keyEventsRedisTemplate(factory: ReactiveRedisConnectionFactory): ReactiveRedisTemplate<String, String> {
        val keySerializer = StringRedisSerializer()
        val valueSerializer = StringRedisSerializer()

        val context = RedisSerializationContext
            .newSerializationContext<String, String>(keySerializer)
            .value(valueSerializer)
            .build()

        return ReactiveRedisTemplate(factory, context)
    }

    @Bean
    fun reactiveRedisSessionRepository(
        sessionRedisOperations: ReactiveRedisOperations<String, Any>,
        keyEventsRedisTemplate: ReactiveRedisTemplate<String, String>
    ): ReactiveRedisIndexedSessionRepository {
        val repository = ReactiveRedisIndexedSessionRepository(sessionRedisOperations, keyEventsRedisTemplate)
        repository.setDefaultMaxInactiveInterval(Duration.ofSeconds(1800))
        repository.setRedisKeyNamespace("spring:session:oauth2")
        return repository
    }
}
