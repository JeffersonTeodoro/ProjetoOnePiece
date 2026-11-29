package br.com.onepiecemarket.shipping;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(CorreiosProperties.class)
public class CorreiosConfig {
}
