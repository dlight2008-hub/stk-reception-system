package com.example.eventreception.controller;

import com.example.eventreception.service.DashboardService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class DashboardController {
    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping({"/", "/dashboard"})
    public String dashboard(Model model) {
        model.addAttribute("view", dashboardService.loadDashboard());
        return "dashboard/index";
    }

    @GetMapping("/events")
    public String events() {
        return "events/index";
    }

    @GetMapping("/participants")
    public String participants() {
        return "participants/index";
    }

    @GetMapping("/allocations")
    public String allocations() {
        return "allocations/index";
    }

    @GetMapping("/materials")
    public String materials() {
        return "materials/index";
    }
}
