package com.cloudfoundations.demo.dto;

import com.cloudfoundations.demo.model.EnvironmentTier;
import com.cloudfoundations.demo.model.HealthSignal;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

/**
 * DTO for Thymeleaf binding. Keeps the web layer decoupled from persistence lifecycle details.
 */
public class DeploymentEnvironmentForm {

    private Long id;

    @NotBlank
    @Size(max = 120)
    private String name;

    @NotNull
    private EnvironmentTier tier;

    @NotNull
    private HealthSignal healthSignal;

    @Min(0)
    @Max(10_000)
    private int componentCount;

    @Size(max = 2000)
    private String notes;

    @Size(max = 120)
    private String lastDeploymentLabel;

    @NotNull
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime lastDeployedAt;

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

    public LocalDateTime getLastDeployedAt() {
        return lastDeployedAt;
    }

    public void setLastDeployedAt(LocalDateTime lastDeployedAt) {
        this.lastDeployedAt = lastDeployedAt;
    }
}
