package com.crisisnet;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * CrisisNet Application Entry Point.
 *
 * @SpringBootApplication is a meta-annotation that combines:
 *   - @Configuration      → marks this class as a Spring config source
 *   - @EnableAutoConfiguration → activates Spring Boot's auto-wiring magic
 *   - @ComponentScan      → scans com.crisisnet.** for Spring beans
 */
@SpringBootApplication
public class CrisisNetApplication {

    public static void main(String[] args) {
        SpringApplication.run(CrisisNetApplication.class, args);
    }
}