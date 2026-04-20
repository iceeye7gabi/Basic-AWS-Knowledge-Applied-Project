package com.cloudfoundations.demo.repository;

import com.cloudfoundations.demo.model.DeploymentEnvironment;
import com.cloudfoundations.demo.model.EnvironmentTier;
import com.cloudfoundations.demo.model.HealthSignal;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DeploymentEnvironmentRepository extends JpaRepository<DeploymentEnvironment, Long> {

    List<DeploymentEnvironment> findByTier(EnvironmentTier tier);

    long countByHealthSignal(HealthSignal healthSignal);
}
