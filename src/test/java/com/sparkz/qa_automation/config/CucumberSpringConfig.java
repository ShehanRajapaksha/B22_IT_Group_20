package com.sparkz.qa_automation.config;

import io.cucumber.spring.CucumberContextConfiguration;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.ContextConfiguration;

/**
 * Lightweight Spring test context for Cucumber scenario-scoped dependency injection
 * (uses cucumber-spring without requiring a Spring Boot main application class).
 */
@CucumberContextConfiguration
@ContextConfiguration(classes = CucumberSpringConfig.SpringConfig.class)
public class CucumberSpringConfig {

    @Configuration
    @ComponentScan(basePackages = {
            "com.sparkz.qa_automation.context",
            "com.sparkz.qa_automation.api"
    })
    public static class SpringConfig {
    }
}
