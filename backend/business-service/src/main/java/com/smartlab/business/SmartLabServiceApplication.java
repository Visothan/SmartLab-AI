package com.smartlab.business;

import com.smartlab.business.config.FaultTriageProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableJpaAuditing
@EnableAsync
@EnableConfigurationProperties(FaultTriageProperties.class)
public class SmartLabServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(SmartLabServiceApplication.class, args);
    }
}
