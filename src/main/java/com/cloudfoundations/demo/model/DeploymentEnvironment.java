package com.cloudfoundations.demo.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;

@Entity
@Table(name = "deployment_environments")
public class DeploymentEnvironment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Size(max = 120)
    @Column(nullable = false, length = 120)
    private String name;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private EnvironmentTier tier;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private HealthSignal healthSignal;

    /**
     * Count of logical components (web, API, worker). Mirrors how teams track service inventory.
     */
    @Min(0)
    @Max(10_000)
    @Column(nullable = false)
    private int componentCount;

    @Size(max = 2000)
    @Column(length = 2000)
    private String notes;

    @Size(max = 120)
    @Column(length = 120)
    private String lastDeploymentLabel;

    @Column(nullable = false)
    private Instant lastDeployedAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public EnvironmentTier getTier() {
        return tier;
    }

    public void setTier(EnvironmentTier tier) {
        this.tier = tier;
    }

    public HealthSignal getHealthSignal() {
        return healthSignal;
    }

    public void setHealthSignal(HealthSignal healthSignal) {
        this.healthSignal = healthSignal;
    }

    public int getComponentCount() {
        return componentCount;
    }

    public void setComponentCount(int componentCount) {
        this.componentCount = componentCount;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public String getLastDeploymentLabel() {
        return lastDeploymentLabel;
    }

    public void setLastDeploymentLabel(String lastDeploymentLabel) {
        this.lastDeploymentLabel = lastDeploymentLabel;
    }

    public Instant getLastDeployedAt() {
        return lastDeployedAt;
    }

    public void setLastDeployedAt(Instant lastDeployedAt) {
        this.lastDeployedAt = lastDeployedAt;
    }
}
