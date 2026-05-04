package com.skydelay;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Punto de entrada de la API.
 *
 * Levanta Spring Boot, JPA, Flyway y, si {@code skydelay.seed.enabled=true},
 * dispara el {@code SyntheticDataSeeder} la primera vez que la BD está vacía.
 */
@SpringBootApplication
public class SkyDelayApplication {

    public static void main(String[] args) {
        SpringApplication.run(SkyDelayApplication.class, args);
    }
}
