package com.highlight.post.config;

import com.highlight.post.entity.redis.HighlightStorage;
import com.highlight.post.entity.redis.ReelsHistory;
import jakarta.annotation.Nonnull;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.jedis.JedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.convert.KeyspaceConfiguration;
import org.springframework.data.redis.core.convert.MappingConfiguration;
import org.springframework.data.redis.core.index.IndexConfiguration;
import org.springframework.data.redis.core.mapping.RedisMappingContext;
import org.springframework.data.redis.serializer.StringRedisSerializer;
import org.springframework.integration.config.EnableIntegration;
import org.springframework.scheduling.annotation.AsyncConfigurer;

import java.util.List;

@EnableCaching
@Configuration
@EnableIntegration
public class RedisConfig implements AsyncConfigurer {

    @Value("${spring.data.redis.host}")
    private String redisHost;

    @Value("${spring.data.redis.port}")
    private int redisPort;

    /**
     * Configures a standalone Redis connection using Jedis.
     *
     * @return JedisConnectionFactory
     */
    @Bean
    public JedisConnectionFactory jedisConnectionFactory() {
        RedisStandaloneConfiguration config = new RedisStandaloneConfiguration();
        config.setHostName(redisHost);
        config.setPort(redisPort);
        return new JedisConnectionFactory(config);
    }

    /**
     * Configures the RedisTemplate for general string-based key-value operations.
     *
     * @param connectionFactory JedisConnectionFactory
     * @return RedisTemplate instance
     */
    @Bean
    public RedisTemplate<String, String> redisTemplate(JedisConnectionFactory connectionFactory) {
        RedisTemplate<String, String> template = new RedisTemplate<>();
        template.setConnectionFactory(connectionFactory);
        template.setKeySerializer(new StringRedisSerializer());
        template.setValueSerializer(new StringRedisSerializer());
        return template;
    }
    /**
     * Configures the Redis mapping context for custom keyspace.
     *
     * @return RedisMappingContext
     */
    @Bean
    public RedisMappingContext redisMappingContext() {
        MappingConfiguration mappingConfig = new MappingConfiguration(new IndexConfiguration(), new CustomKeyspaceConfiguration());
        return new RedisMappingContext(mappingConfig);
    }

    /**
     * Custom keyspace configuration for Redis entities.
     */
    public static class CustomKeyspaceConfiguration extends KeyspaceConfiguration {

        @Nonnull
        @Override
        protected Iterable<KeyspaceSettings> initialConfiguration() {
            return List.of(
                    new KeyspaceSettings(HighlightStorage.class, "reels_auth"),
                    new KeyspaceSettings(ReelsHistory.class, "reels_history")
            );
        }
    }
}