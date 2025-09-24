package com.collicode.authservice.config

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.data.redis.connection.ReactiveRedisConnectionFactory
import org.springframework.data.redis.core.ReactiveRedisOperations
import org.springframework.data.redis.core.ReactiveRedisTemplate
import org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer
import org.springframework.data.redis.serializer.RedisSerializationContext
import org.springframework.data.redis.serializer.StringRedisSerializer
import org.springframework.session.data.redis.ReactiveRedisSessionRepository
import org.springframework.session.data.redis.config.annotation.web.server.EnableRedisWebSession
import java.time.Duration

@Configuration
@EnableRedisWebSession(
    maxInactiveIntervalInSeconds = 1800,
    redisNamespace = "spring:session:oauth2"
)
class SessionConfig {

    @Bean
    fun reactiveRedisOperations(factory: ReactiveRedisConnectionFactory): ReactiveRedisOperations<String, Any> {
        val keySerializer = StringRedisSerializer()
        val valueSerializer = Jackson2JsonRedisSerializer(Any::class.java)

        val context = RedisSerializationContext
            .newSerializationContext<String, Any>(keySerializer)
            .value(valueSerializer)
            .hashKey(keySerializer)
            .hashValue(valueSerializer)
            .build()

        return ReactiveRedisTemplate(factory, context)
    }

    @Bean
    fun reactiveRedisSessionRepository(
        redisOps: ReactiveRedisOperations<String, Any>
    ): ReactiveRedisSessionRepository {
        val repository = ReactiveRedisSessionRepository(redisOps)
        repository.setDefaultMaxInactiveInterval(Duration.ofSeconds(1800))
        repository.setRedisKeyNamespace("spring:session:oauth2")
        return repository
    }
}
