package com.cloudfoundations.demo.model;

/**
 * Represents typical deployment stages. In AWS terms, you often isolate workloads across
 * accounts or VPCs per environment to limit blast radius and apply different controls.
 */
public enum EnvironmentTier {
    DEV,
    TEST,
    PROD
}
