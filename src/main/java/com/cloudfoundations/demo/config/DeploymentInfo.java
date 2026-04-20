package com.cloudfoundations.demo.config;

import java.time.Instant;

import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Records when this JVM finished starting. On ECS/Fargate this is effectively the time the task
 * became ready behind the load balancer (close to "deploy time" for a single-task demo).
 */
@Component
public class DeploymentInfo {

    private volatile Instant applicationReadyAt;

    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady() {
        applicationReadyAt = Instant.now();
    }

    public Instant getServiceReadyAt() {
        Instant at = applicationReadyAt;
        return at != null ? at : Instant.now();
    }
}
