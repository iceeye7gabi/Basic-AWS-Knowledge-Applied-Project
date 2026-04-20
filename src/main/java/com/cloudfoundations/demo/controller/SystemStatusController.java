package com.cloudfoundations.demo.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Human-friendly status page that complements Spring Boot Actuator's machine-oriented endpoints.
 * Together they illustrate layered health reporting (user-facing vs automation-facing).
 */
@Controller
public class SystemStatusController {

    @Value("${spring.application.name}")
    private String applicationName;

    @GetMapping("/status")
    public String status(Model model) {
        model.addAttribute("applicationName", applicationName);
        return "status";
    }
}
