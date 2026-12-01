package br.com.gestaoreceitas.controller;

import br.com.gestaoreceitas.dto.NecessidadeResponse;
import br.com.gestaoreceitas.dto.ProducaoRequest;
import br.com.gestaoreceitas.dto.ProducaoResponse;
import br.com.gestaoreceitas.service.ProducaoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Produções de receitas com baixa do estoque. */
@RestController
@RequestMapping("/api/producoes")
public class ProducaoApiController {

    private final ProducaoService producaoService;

    public ProducaoApiController(ProducaoService producaoService) {
        this.producaoService = producaoService;
    }

    @GetMapping
    public List<ProducaoResponse> listar() {
        return producaoService.listar().stream().map(ProducaoResponse::de).toList();
    }

    /** O que a produção consumiria de cada ingrediente e se há estoque (não salva nada). */
    @GetMapping("/necessidades")
    public List<NecessidadeResponse> necessidades(@RequestParam Long receitaId,
                                                  @RequestParam(defaultValue = "1") int lotes) {
        return producaoService.necessidades(receitaId, lotes);
    }

    /** 400 se faltar estoque, se a data estiver no futuro ou os dados forem inválidos. */
    @PostMapping
    public ResponseEntity<ProducaoResponse> registrar(@Valid @RequestBody ProducaoRequest dados) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ProducaoResponse.de(producaoService.registrar(dados)));
    }
}
