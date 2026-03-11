package com.reception.system.controller;

import com.reception.system.service.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping({"/", "/dashboard"})
    public String index(Model model) {
        model.addAttribute("summary", dashboardService.getSummary());
        return "index";
    }
}
