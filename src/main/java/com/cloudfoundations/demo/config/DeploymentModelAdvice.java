package com.cloudfoundations.demo.config;

import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

import org.springframework.core.env.Environment;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice(annotations = Controller.class)
public class DeploymentModelAdvice {

    private static final DateTimeFormatter UTC_LABEL =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneOffset.UTC);

    private final DeploymentInfo deploymentInfo;
    private final Environment environment;

    public DeploymentModelAdvice(DeploymentInfo deploymentInfo, Environment environment) {
        this.deploymentInfo = deploymentInfo;
        this.environment = environment;
    }

    @ModelAttribute
    public void addDeploymentBanner(Model model) {
        String deployedBy = environment.getProperty("app.deploy.display-name", "Gabi");
        String startedAtUtc = UTC_LABEL.format(deploymentInfo.getServiceReadyAt()) + " UTC";
        model.addAttribute("deployedByDisplayName", deployedBy);
        model.addAttribute("serviceStartedAtUtcLabel", startedAtUtc);
    }
}
