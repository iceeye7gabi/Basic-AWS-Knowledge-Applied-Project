package com.cloudfoundations.demo.service;

import com.cloudfoundations.demo.repository.DeploymentEnvironmentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;

@ExtendWith(MockitoExtension.class)
class DeploymentEnvironmentServiceTest {

    @Mock
    private DeploymentEnvironmentRepository repository;

    @InjectMocks
    private DeploymentEnvironmentService service;

    @Test
    void describeOperationalPosture_prioritizesDownSignals() {
        assertEquals(
                "Attention needed: at least one environment is DOWN.",
                service.describeOperationalPosture(10, 0, 1)
        );
    }

    @Test
    void describeOperationalPosture_reportsDegradedWhenNoDown() {
        assertEquals(
                "Caution: degraded signals detected; investigate before scaling out.",
                service.describeOperationalPosture(2, 1, 0)
        );
    }

    @Test
    void describeOperationalPosture_reportsHealthyWhenAllUp() {
        assertEquals(
                "Healthy fleet posture: all tracked environments are UP.",
                service.describeOperationalPosture(3, 0, 0)
        );
    }

    @Test
    void describeOperationalPosture_handlesEmptyFleet() {
        assertEquals(
                "No environments registered yet.",
                service.describeOperationalPosture(0, 0, 0)
        );
    }
}
