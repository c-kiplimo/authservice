package com.collicode.authservice.config

import com.collicode.authservice.model.UserSession
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.data.redis.connection.ReactiveRedisConnectionFactory
import org.springframework.data.redis.connection.RedisPassword
import org.springframework.data.redis.connection.RedisStandaloneConfiguration
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory
import org.springframework.data.redis.core.ReactiveRedisTemplate
import org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer
import org.springframework.data.redis.serializer.RedisSerializationContext
import org.springframework.data.redis.serializer.StringRedisSerializer

@Configuration
class RedisConfig {

    @Bean
    fun reactiveRedisConnectionFactory(): LettuceConnectionFactory {
        val redisConfig = RedisStandaloneConfiguration("localhost", 6379)
        redisConfig.password = RedisPassword.of("Super@4321")
        return LettuceConnectionFactory(redisConfig)
    }

    @Bean
    fun reactiveRedisTemplate(connectionFactory: ReactiveRedisConnectionFactory): ReactiveRedisTemplate<String, UserSession> {
        val serializationContext = RedisSerializationContext
            .newSerializationContext<String, UserSession>(StringRedisSerializer())
            .value(Jackson2JsonRedisSerializer(UserSession::class.java))
            .build()

        return ReactiveRedisTemplate(connectionFactory, serializationContext)
    }
}

