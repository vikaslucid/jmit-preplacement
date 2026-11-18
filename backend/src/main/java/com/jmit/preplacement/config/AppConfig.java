package com.jmit.preplacement.config;

import com.jmit.preplacement.service.ReadinessCalculator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Wires plain (non-Spring) classes into the application context. */
@Configuration
public class AppConfig {

    @Bean
    public ReadinessCalculator readinessCalculator(AppProperties props) {
        AppProperties.Readiness r = props.readiness();
        return new ReadinessCalculator(r.techWeight(), r.buildingCutoff(), r.readyCutoff());
    }
}
