package com.cloudfoundations.demo.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class ConceptsController {

    @GetMapping("/concepts")
    public String concepts() {
        return "concepts";
    }
}
