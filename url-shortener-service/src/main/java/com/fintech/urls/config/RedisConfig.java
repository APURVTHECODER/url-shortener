package com.fintech.urls.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;

/**
 * Redis wiring for the read-through cache layer.
 *
 * <p>Uses {@link StringRedisSerializer} for keys (so {@code redis-cli GET url:abc}
 * works) and a Jackson-based value serializer that preserves type info — this
 * lets us cache the full {@code CachedUrl} DTO (longUrl + expiresAt) rather
 * than just the string, so expiration checks are made without a DB hit.
 */
@Configuration //marks this class as a Spring configuration class, allowing it to define beans and customize the application context
public class RedisConfig {

    @Bean //defines a bean in the Spring application context, making it available for dependency injection
    public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory cf) {
        RedisTemplate<String, Object> tpl = new RedisTemplate<>();
        tpl.setConnectionFactory(cf);

        StringRedisSerializer keySer = new StringRedisSerializer();
        GenericJackson2JsonRedisSerializer valSer =
                new GenericJackson2JsonRedisSerializer(new ObjectMapper().findAndRegisterModules());

        tpl.setKeySerializer(keySer);
        tpl.setHashKeySerializer(keySer);
        tpl.setValueSerializer(valSer);
        tpl.setHashValueSerializer(valSer);

        tpl.setEnableTransactionSupport(false);
        tpl.afterPropertiesSet();
        return tpl;
    }
}
