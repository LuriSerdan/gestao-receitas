package br.com.gestaoreceitas.controller;

import br.com.gestaoreceitas.dto.IngredienteResponse;
import br.com.gestaoreceitas.service.Datas;
import br.com.gestaoreceitas.service.EstoqueService;
import br.com.gestaoreceitas.service.VendaService;
import br.com.gestaoreceitas.service.RelatorioService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/** Página inicial com os indicadores calculados a partir do banco. */
@Controller
public class DashboardController {

    private final RelatorioService relatorioService;
    private final EstoqueService estoqueService;
    private final VendaService vendaService;

    public DashboardController(RelatorioService relatorioService, EstoqueService estoqueService,
                               VendaService vendaService) {
        this.relatorioService = relatorioService;
        this.estoqueService = estoqueService;
        this.vendaService = vendaService;
    }

    @GetMapping("/")
    public String dashboard(Model model) {
        model.addAttribute("dashboard", relatorioService.dashboard());
        model.addAttribute("vendasMes", vendaService.resumo(Datas.hoje().withDayOfMonth(1), Datas.hoje()));
        model.addAttribute("estoqueBaixo", estoqueService.estoqueBaixo().stream().map(IngredienteResponse::de).toList());
        return "dashboard";
    }
}
