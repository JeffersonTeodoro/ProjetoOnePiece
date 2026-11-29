package br.com.onepiecemarket.integration.liga;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.client.RestClientCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;

import java.time.Duration;

@Configuration
@EnableConfigurationProperties(LigaOnePieceProperties.class)
public class LigaOnePieceConfig {

    @Bean
    RestClientCustomizer ligaOnePieceTimeoutCustomizer(LigaOnePieceProperties properties) {
        return builder -> {
            SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
            factory.setConnectTimeout(toMillis(properties.connectTimeout(), Duration.ofSeconds(3)));
            factory.setReadTimeout(toMillis(properties.readTimeout(), Duration.ofSeconds(10)));
            builder.requestFactory(factory);
        };
    }

    @Bean
    LigaOnePieceClient ligaOnePieceClient(
            org.springframework.web.client.RestClient.Builder builder,
            LigaOnePieceProperties properties,
            LigaApiUsageRepository usageRepository) {
        return new ReefApiLigaOnePieceClient(builder, properties, usageRepository);
    }

    private static int toMillis(Duration value, Duration defaultValue) {
        Duration duration = value == null ? defaultValue : value;
        return Math.toIntExact(Math.min(duration.toMillis(), Integer.MAX_VALUE));
    }
}
