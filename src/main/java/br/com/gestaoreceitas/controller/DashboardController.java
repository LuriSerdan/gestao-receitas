package br.com.gestaoreceitas.controller;

import br.com.gestaoreceitas.dto.IngredienteResponse;
import br.com.gestaoreceitas.service.EstoqueService;
import br.com.gestaoreceitas.service.RelatorioService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/** Página inicial com os indicadores calculados a partir do banco. */
@Controller
public class DashboardController {

    private final RelatorioService relatorioService;
    private final EstoqueService estoqueService;

    public DashboardController(RelatorioService relatorioService, EstoqueService estoqueService) {
        this.relatorioService = relatorioService;
        this.estoqueService = estoqueService;
    }

    @GetMapping("/")
    public String dashboard(Model model) {
        model.addAttribute("dashboard", relatorioService.dashboard());
        model.addAttribute("estoqueBaixo", estoqueService.estoqueBaixo().stream().map(IngredienteResponse::de).toList());
        return "dashboard";
    }
}
