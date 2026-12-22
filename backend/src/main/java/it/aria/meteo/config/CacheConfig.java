package it.aria.meteo.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.atomic.AtomicBoolean;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCache;
import org.springframework.cache.support.SimpleCacheManager;
import lombok.extern.slf4j.Slf4j;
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
                new LoggingCache("forecast", forecast),
                new LoggingCache("cities", cities)
        ));
        return manager;
    }

    // @Cacheable non esegue il metodo quando la cache risponde, quindi un
    // log dentro WeatherService non vedrebbe mai gli hit. Logghiamo qui,
    // nella cache stessa: nome della cache e chiave, che per le previsioni
    // è la cella arrotondata e per le città il nome normalizzato, mai la
    // posizione esatta dell'utente.
    @Slf4j
    static class LoggingCache extends CaffeineCache {

        LoggingCache(String name, com.github.benmanes.caffeine.cache.Cache<Object, Object> cache) {
            super(name, cache);
        }

        @Override
        public <T> T get(Object key, Callable<T> valueLoader) {
            // Con sync = true Spring passa qui il metodo da eseguire solo
            // in caso di miss: se il loader parte, la cache non aveva la voce.
            var loaded = new AtomicBoolean(false);
            T value = super.get(key, () -> {
                loaded.set(true);
                return valueLoader.call();
            });
            if (loaded.get()) {
                log.debug("Cache {} miss per chiave {}: chiamo il provider", getName(), key);
            } else {
                log.info("Cache {} intervenuta per chiave {}: nessuna chiamata al provider",
                        getName(), key);
            }
            return value;
        }
    }
}
