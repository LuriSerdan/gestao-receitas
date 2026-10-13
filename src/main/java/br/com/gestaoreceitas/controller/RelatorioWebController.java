package br.com.gestaoreceitas.controller;

import br.com.gestaoreceitas.exception.RegraNegocioException;
import br.com.gestaoreceitas.service.RelatorioService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;

/** Página de relatórios gerais com filtro por período. */
@Controller
public class RelatorioWebController {

    private final RelatorioService relatorioService;

    public RelatorioWebController(RelatorioService relatorioService) {
        this.relatorioService = relatorioService;
    }

    @GetMapping("/relatorios")
    public String relatorios(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
                             @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim,
                             Model model) {
        model.addAttribute("inicio", inicio);
        model.addAttribute("fim", fim);
        try {
            model.addAttribute("relatorio", relatorioService.gerar(inicio, fim));
        } catch (RegraNegocioException e) {
            model.addAttribute("erroFiltro", e.getMessage());
            model.addAttribute("relatorio", relatorioService.gerar(null, null));
        }
        return "relatorios/index";
    }
}
