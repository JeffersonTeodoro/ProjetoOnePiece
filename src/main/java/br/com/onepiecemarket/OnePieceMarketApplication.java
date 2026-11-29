package br.com.onepiecemarket;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@EnableCaching
public class OnePieceMarketApplication {

    public static void main(String[] args) {
        SpringApplication.run(OnePieceMarketApplication.class, args);
    }
}
