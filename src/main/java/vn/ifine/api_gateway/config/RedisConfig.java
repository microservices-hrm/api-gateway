package vn.ifine.api_gateway.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.ReactiveRedisConnectionFactory;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.StringRedisSerializer;
import vn.ifine.api_gateway.model.SessionCacheEntry;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

@Configuration
public class RedisConfig {

    @Bean
    public ReactiveRedisTemplate<String, SessionCacheEntry> sessionRedisTemplate(
            ReactiveRedisConnectionFactory connectionFactory) {

        // Cấu hình lưu Key dưới dạng String bình thường
        StringRedisSerializer keySerializer = new StringRedisSerializer();

        // Cấu hình lưu Value dưới dạng JSON thay vì chuỗi byte khó đọc
        ObjectMapper objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
        objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

        Jackson2JsonRedisSerializer<SessionCacheEntry> valueSerializer =
                new Jackson2JsonRedisSerializer<>(objectMapper, SessionCacheEntry.class);

        RedisSerializationContext.RedisSerializationContextBuilder<String, SessionCacheEntry> builder =
                RedisSerializationContext.newSerializationContext(keySerializer);

        RedisSerializationContext<String, SessionCacheEntry> context =
                builder.value(valueSerializer).build();

        return new ReactiveRedisTemplate<>(connectionFactory, context);
    }
}