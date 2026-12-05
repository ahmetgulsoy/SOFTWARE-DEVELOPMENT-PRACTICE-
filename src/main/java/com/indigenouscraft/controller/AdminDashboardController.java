package com.indigenouscraft.controller;

import com.indigenouscraft.enums.DashboardPeriod;
import com.indigenouscraft.service.AdminDashboardService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

import java.util.Locale;

@Controller
public class AdminDashboardController {
    private final AdminDashboardService dashboard;

    public AdminDashboardController(AdminDashboardService dashboard) {
        this.dashboard = dashboard;
    }

    @GetMapping("/admin/dashboard")
    public String show(@RequestParam(defaultValue = "day") String period, Model model) {
        DashboardPeriod selected;
        try {
            selected = DashboardPeriod.valueOf(period.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose day, week, or month");
        }
        model.addAttribute("selectedPeriod", selected.name().toLowerCase(Locale.ROOT));
        model.addAttribute("metrics", dashboard.getMetrics(selected));
        return "admin/dashboard";
    }
}
