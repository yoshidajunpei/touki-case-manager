package io.github.yoshidajunpei.touki.web;

import io.github.yoshidajunpei.touki.service.CaseService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class DashboardController {

    private final CaseService caseService;

    public DashboardController(CaseService caseService) {
        this.caseService = caseService;
    }

    @GetMapping("/")
    public String dashboard(Model model) {
        model.addAttribute("summary", caseService.dashboard());
        model.addAttribute("today", caseService.today());
        return "dashboard";
    }
}
