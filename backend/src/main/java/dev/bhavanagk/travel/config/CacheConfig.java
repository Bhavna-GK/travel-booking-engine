package dev.bhavanagk.travel.config;

import java.time.Duration;

import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;

/**
 * Search results are cached in Redis for a short time. Seat availability shown in search
 * may be slightly stale, but every booking re-checks the seat under a database lock,
 * and each successful booking evicts the search cache.
 */
@Configuration
@EnableCaching
public class CacheConfig {

    public static final String FLIGHT_SEARCH = "flightSearch";

    @Bean
    RedisCacheConfiguration redisCacheConfiguration() {
        return RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(Duration.ofMinutes(5))
                .disableCachingNullValues();
    }
}
