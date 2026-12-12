package com.lume.backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Lumé Restaurant Spring Boot Backend ana giriş sınıfı.
 */
@SpringBootApplication
@EnableScheduling
public class LumeBackendApplication {
    public static void main(String[] args) {
        SpringApplication.run(LumeBackendApplication.class, args);
    }
}
