package com.cloudfoundations.demo.config;

import com.cloudfoundations.demo.model.DeploymentEnvironment;
import com.cloudfoundations.demo.model.EnvironmentTier;
import com.cloudfoundations.demo.model.HealthSignal;
import com.cloudfoundations.demo.repository.DeploymentEnvironmentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Instant;

@Configuration
public class DataInitializer {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    @Bean
    CommandLineRunner seedDeploymentEnvironments(DeploymentEnvironmentRepository repository) {
        return args -> {
            if (repository.count() > 0) {
                log.info("Skipping seed data; environments already present.");
                return;
            }

            repository.save(sample("Payments Dev", EnvironmentTier.DEV, HealthSignal.UP, 3,
                    "Feature branches deploy here first. Stateless API tier behind a single instance for cost control.",
                    "build-1842", Instant.parse("2026-04-18T10:15:00Z")));

            repository.save(sample("Payments Test", EnvironmentTier.TEST, HealthSignal.DEGRADED, 4,
                    "Integration tests and soak tests. Mirrors prod topology at smaller scale.",
                    "release-12.4.0-rc1", Instant.parse("2026-04-19T08:40:00Z")));

            repository.save(sample("Payments Prod", EnvironmentTier.PROD, HealthSignal.UP, 6,
                    "Multi-AZ style resilience is modeled conceptually: separate tiers, health signals, and DR notes.",
                    "release-12.3.2", Instant.parse("2026-04-20T05:05:00Z")));

            log.info("Loaded sample deployment environments for Cloud Practitioner walkthrough.");
        };
    }

    private static DeploymentEnvironment sample(
            String name,
            EnvironmentTier tier,
            HealthSignal health,
            int components,
            String notes,
            String deploymentLabel,
            Instant deployedAt
    ) {
        DeploymentEnvironment env = new DeploymentEnvironment();
        env.setName(name);
        env.setTier(tier);
        env.setHealthSignal(health);
        env.setComponentCount(components);
        env.setNotes(notes);
        env.setLastDeploymentLabel(deploymentLabel);
        env.setLastDeployedAt(deployedAt);
        return env;
    }
}
