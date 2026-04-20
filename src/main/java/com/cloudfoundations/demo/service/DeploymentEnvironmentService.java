package com.cloudfoundations.demo.service;

import com.cloudfoundations.demo.dto.DeploymentEnvironmentForm;
import com.cloudfoundations.demo.model.DeploymentEnvironment;
import com.cloudfoundations.demo.model.HealthSignal;
import com.cloudfoundations.demo.repository.DeploymentEnvironmentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

@Service
public class DeploymentEnvironmentService {

    private final DeploymentEnvironmentRepository repository;

    public DeploymentEnvironmentService(DeploymentEnvironmentRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<DeploymentEnvironment> findAll() {
        return repository.findAll();
    }

    @Transactional(readOnly = true)
    public Optional<DeploymentEnvironment> findById(long id) {
        return repository.findById(id);
    }

    @Transactional
    public DeploymentEnvironment save(DeploymentEnvironmentForm form) {
        DeploymentEnvironment entity = form.getId() == null
                ? new DeploymentEnvironment()
                : repository.findById(form.getId()).orElseThrow(() -> new IllegalArgumentException("Unknown id"));

        apply(form, entity);
        return repository.save(entity);
    }

    @Transactional
    public void deleteById(long id) {
        repository.deleteById(id);
    }

    @Transactional(readOnly = true)
    public DashboardSnapshot buildDashboardSnapshot() {
        long up = repository.countByHealthSignal(HealthSignal.UP);
        long degraded = repository.countByHealthSignal(HealthSignal.DEGRADED);
        long down = repository.countByHealthSignal(HealthSignal.DOWN);
        return new DashboardSnapshot(repository.count(), up, degraded, down, describeOperationalPosture(up, degraded, down));
    }

    /**
     * Pure function friendly to unit tests: turns raw counts into a human-readable posture label.
     * Mirrors how operators might roll up target health for a fleet behind a load balancer.
     */
    public String describeOperationalPosture(long upCount, long degradedCount, long downCount) {
        if (downCount > 0) {
            return "Attention needed: at least one environment is DOWN.";
        }
        if (degradedCount > 0) {
            return "Caution: degraded signals detected; investigate before scaling out.";
        }
        if (upCount == 0) {
            return "No environments registered yet.";
        }
        return "Healthy fleet posture: all tracked environments are UP.";
    }

    private static void apply(DeploymentEnvironmentForm form, DeploymentEnvironment entity) {
        entity.setName(form.getName().trim());
        entity.setTier(form.getTier());
        entity.setHealthSignal(form.getHealthSignal());
        entity.setComponentCount(form.getComponentCount());
        entity.setNotes(blankToNull(form.getNotes()));
        entity.setLastDeploymentLabel(blankToNull(form.getLastDeploymentLabel()));
        entity.setLastDeployedAt(form.getLastDeployedAt().atOffset(ZoneOffset.UTC).toInstant());
    }

    private static String blankToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    public record DashboardSnapshot(long totalEnvironments, long upCount, long degradedCount, long downCount, String postureSummary) {
    }
}
