package it.aria.meteo.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import java.time.Duration;
import java.util.List;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCache;
import org.springframework.cache.support.SimpleCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableCaching
public class CacheConfig {

    // Cache in memoria nel processo: Aria gira in una sola istanza, quindi
    // non serve Redis condiviso. Al riavvio le cache sono vuote e si
    // riempiono da sole con le prime richieste.
    @Bean
    CacheManager cacheManager() {
        // Previsioni: il frontend aggiorna ogni 15 minuti, quindi dopo 10
        // minuti vogliamo dati nuovi. expireAfterWrite fa scadere la voce
        // dalla scrittura anche se viene letta spesso: una città popolare
        // non deve restare congelata alla prima risposta.
        var forecast = Caffeine.newBuilder()
                .maximumSize(500)
                .expireAfterWrite(Duration.ofMinutes(10))
                .build();

        // Ricerca città: le località non si spostano, un giorno di cache
        // risparmia chiamate al geocoding senza rischi di dati vecchi.
        var cities = Caffeine.newBuilder()
                .maximumSize(1_000)
                .expireAfterWrite(Duration.ofHours(24))
                .build();

        var manager = new SimpleCacheManager();
        manager.setCaches(List.of(
                new CaffeineCache("forecast", forecast),
                new CaffeineCache("cities", cities)
        ));
        return manager;
    }
}
