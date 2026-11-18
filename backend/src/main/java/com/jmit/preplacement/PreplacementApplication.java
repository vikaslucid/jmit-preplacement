package com.jmit.preplacement;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/** Entry point. @ConfigurationPropertiesScan picks up {@code AppProperties}. */
@SpringBootApplication
@ConfigurationPropertiesScan
public class PreplacementApplication {
    public static void main(String[] args) {
        SpringApplication.run(PreplacementApplication.class, args);
    }
}
