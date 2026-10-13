package br.com.gestaoreceitas.controller;

import br.com.gestaoreceitas.dto.DashboardResponse;
import br.com.gestaoreceitas.dto.RelatorioResponse;
import br.com.gestaoreceitas.service.RelatorioService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

/** API de relatórios (exige login). Datas no formato AAAA-MM-DD. */
@RestController
@RequestMapping("/api/relatorios")
public class RelatorioApiController {

    private final RelatorioService relatorioService;

    public RelatorioApiController(RelatorioService relatorioService) {
        this.relatorioService = relatorioService;
    }

    /** GET /api/relatorios?inicio=2026-01-01&fim=2026-12-31 (datas inclusivas, pela data de criação). */
    @GetMapping
    public RelatorioResponse relatorio(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim) {
        return relatorioService.gerar(inicio, fim);
    }

    @GetMapping("/dashboard")
    public DashboardResponse dashboard() {
        return relatorioService.dashboard();
    }
}
