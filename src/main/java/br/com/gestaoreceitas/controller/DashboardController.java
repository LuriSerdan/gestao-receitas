package br.com.gestaoreceitas.controller;

import br.com.gestaoreceitas.service.RelatorioService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/** Página inicial com os indicadores calculados a partir do banco. */
@Controller
public class DashboardController {

    private final RelatorioService relatorioService;

    public DashboardController(RelatorioService relatorioService) {
        this.relatorioService = relatorioService;
    }

    @GetMapping("/")
    public String dashboard(Model model) {
        model.addAttribute("dashboard", relatorioService.dashboard());
        return "dashboard";
    }
}
