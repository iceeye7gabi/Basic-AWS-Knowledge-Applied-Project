package com.cloudfoundations.demo.controller;

import com.cloudfoundations.demo.service.DeploymentEnvironmentService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

    private final DeploymentEnvironmentService environmentService;

    public HomeController(DeploymentEnvironmentService environmentService) {
        this.environmentService = environmentService;
    }

    @GetMapping("/")
    public String dashboard(Model model) {
        model.addAttribute("snapshot", environmentService.buildDashboardSnapshot());
        model.addAttribute("environments", environmentService.findAll());
        return "dashboard";
    }
}
