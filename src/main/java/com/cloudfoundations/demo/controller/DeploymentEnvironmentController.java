package com.cloudfoundations.demo.controller;

import com.cloudfoundations.demo.dto.DeploymentEnvironmentForm;
import com.cloudfoundations.demo.model.DeploymentEnvironment;
import com.cloudfoundations.demo.model.EnvironmentTier;
import com.cloudfoundations.demo.model.HealthSignal;
import com.cloudfoundations.demo.service.DeploymentEnvironmentService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Controller
@RequestMapping("/environments")
public class DeploymentEnvironmentController {

    private final DeploymentEnvironmentService environmentService;

    public DeploymentEnvironmentController(DeploymentEnvironmentService environmentService) {
        this.environmentService = environmentService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("environments", environmentService.findAll());
        return "environments/list";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("form", emptyForm());
        model.addAttribute("tiers", EnvironmentTier.values());
        model.addAttribute("healthSignals", HealthSignal.values());
        return "environments/form";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable long id, Model model) {
        DeploymentEnvironment entity = environmentService.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Environment not found"));
        model.addAttribute("form", toForm(entity));
        model.addAttribute("tiers", EnvironmentTier.values());
        model.addAttribute("healthSignals", HealthSignal.values());
        return "environments/form";
    }

    @PostMapping
    public String save(@Valid @ModelAttribute("form") DeploymentEnvironmentForm form, BindingResult bindingResult, Model model) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("tiers", EnvironmentTier.values());
            model.addAttribute("healthSignals", HealthSignal.values());
            return "environments/form";
        }
        environmentService.save(form);
        return "redirect:/environments";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable long id) {
        environmentService.deleteById(id);
        return "redirect:/environments";
    }

    private static DeploymentEnvironmentForm emptyForm() {
        DeploymentEnvironmentForm form = new DeploymentEnvironmentForm();
        form.setName("");
        form.setTier(EnvironmentTier.DEV);
        form.setHealthSignal(HealthSignal.UP);
        form.setComponentCount(1);
        form.setLastDeployedAt(LocalDateTime.now(ZoneOffset.UTC));
        return form;
    }

    private static DeploymentEnvironmentForm toForm(DeploymentEnvironment entity) {
        DeploymentEnvironmentForm form = new DeploymentEnvironmentForm();
        form.setId(entity.getId());
        form.setName(entity.getName());
        form.setTier(entity.getTier());
        form.setHealthSignal(entity.getHealthSignal());
        form.setComponentCount(entity.getComponentCount());
        form.setNotes(entity.getNotes());
        form.setLastDeploymentLabel(entity.getLastDeploymentLabel());
        form.setLastDeployedAt(LocalDateTime.ofInstant(entity.getLastDeployedAt(), ZoneOffset.UTC));
        return form;
    }
}
