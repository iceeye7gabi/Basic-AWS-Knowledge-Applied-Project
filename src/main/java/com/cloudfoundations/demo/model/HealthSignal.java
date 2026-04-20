package com.cloudfoundations.demo.model;

/**
 * Simplified health states for teaching. In production on AWS, health checks (ELB/ALB target
 * groups, ECS/EKS probes) drive routing and auto scaling decisions based on similar signals.
 */
public enum HealthSignal {
    UP,
    DEGRADED,
    DOWN
}
