package com.indigenouscraft.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class AdminPanelController {

    @GetMapping("/admin")
    public String showPanel() {
        return "admin/index";
    }

    @GetMapping("/admin/lookup")
    public String lookup(@RequestParam Target target, @RequestParam Long id) {
        return "redirect:/admin/" + (target == Target.CRAFT ? "crafts/" : "users/") + id;
    }

    public enum Target { CRAFT, USER }
}
