package br.com.gestaoreceitas.controller;

import br.com.gestaoreceitas.dto.ReceitaRequest;
import br.com.gestaoreceitas.dto.ReceitaResponse;
import br.com.gestaoreceitas.dto.ReceitaResumoResponse;
import br.com.gestaoreceitas.dto.ResumoFinanceiroResponse;
import br.com.gestaoreceitas.dto.SimulacaoRequest;
import br.com.gestaoreceitas.model.Receita;
import br.com.gestaoreceitas.service.ReceitaService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

/**
 * API de receitas. Todos os endpoints exigem login;
 * POST, PUT e DELETE exigem também o token CSRF.
 */
@RestController
@RequestMapping("/api/receitas")
public class ReceitaApiController {

    private final ReceitaService receitaService;

    public ReceitaApiController(ReceitaService receitaService) {
        this.receitaService = receitaService;
    }

    /** GET /api/receitas?nome=bolo&categoriaId=5 */
    @GetMapping
    public List<ReceitaResumoResponse> listar(@RequestParam(required = false) String nome,
                                              @RequestParam(required = false) Long categoriaId) {
        return receitaService.listar(nome, categoriaId).stream().map(ReceitaResumoResponse::de).toList();
    }

    @GetMapping("/{id}")
    public ReceitaResponse buscar(@PathVariable Long id) {
        return ReceitaResponse.de(receitaService.buscarPorId(id));
    }

    @PostMapping
    public ResponseEntity<ReceitaResponse> criar(@Valid @RequestBody ReceitaRequest dados) {
        Receita criada = receitaService.criar(dados);
        URI local = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(criada.getId()).toUri();
        return ResponseEntity.created(local).body(ReceitaResponse.de(criada));
    }

    @PutMapping("/{id}")
    public ReceitaResponse atualizar(@PathVariable Long id, @Valid @RequestBody ReceitaRequest dados) {
        return ReceitaResponse.de(receitaService.atualizar(id, dados));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        receitaService.excluir(id);
        return ResponseEntity.noContent().build();
    }

    /** Calcula custos, preço sugerido e lucro sem salvar (pré-visualização). */
    @PostMapping("/simular")
    public ResumoFinanceiroResponse simular(@Valid @RequestBody SimulacaoRequest dados) {
        return receitaService.simular(dados);
    }
}
