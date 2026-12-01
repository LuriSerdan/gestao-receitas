package br.com.gestaoreceitas.controller;

import br.com.gestaoreceitas.dto.HistoricoPrecoResponse;
import br.com.gestaoreceitas.dto.IngredienteRequest;
import br.com.gestaoreceitas.dto.IngredienteResponse;
import br.com.gestaoreceitas.dto.UnidadeMedidaResponse;
import br.com.gestaoreceitas.model.Ingrediente;
import br.com.gestaoreceitas.model.UnidadeMedida;
import br.com.gestaoreceitas.service.HistoricoPrecoService;
import br.com.gestaoreceitas.service.IngredienteService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.Arrays;
import java.util.List;

/**
 * API de ingredientes. Todos os endpoints exigem login;
 * POST, PUT, PATCH e DELETE exigem também o token CSRF.
 */
@RestController
@RequestMapping("/api/ingredientes")
public class IngredienteApiController {

    private final IngredienteService ingredienteService;
    private final HistoricoPrecoService historicoPrecoService;

    public IngredienteApiController(IngredienteService ingredienteService,
                                    HistoricoPrecoService historicoPrecoService) {
        this.ingredienteService = ingredienteService;
        this.historicoPrecoService = historicoPrecoService;
    }

    /** GET /api/ingredientes?nome=far&incluirInativos=true */
    @GetMapping
    public List<IngredienteResponse> listar(@RequestParam(required = false) String nome,
                                            @RequestParam(defaultValue = "false") boolean incluirInativos) {
        return ingredienteService.listar(nome, incluirInativos).stream().map(IngredienteResponse::de).toList();
    }

    /** Unidades de medida aceitas (G, KG, ML, L, UN). */
    @GetMapping("/unidades")
    public List<UnidadeMedidaResponse> unidades() {
        return Arrays.stream(UnidadeMedida.values()).map(UnidadeMedidaResponse::de).toList();
    }

    @GetMapping("/{id}")
    public IngredienteResponse buscar(@PathVariable Long id) {
        return IngredienteResponse.de(ingredienteService.buscarPorId(id));
    }

    /** Histórico de preços do ingrediente, do mais antigo para o mais recente. 404 se não existir. */
    @GetMapping("/{id}/historico")
    public List<HistoricoPrecoResponse> historico(@PathVariable Long id) {
        ingredienteService.buscarPorId(id);
        return historicoPrecoService.listar(id);
    }

    @PostMapping
    public ResponseEntity<IngredienteResponse> criar(@Valid @RequestBody IngredienteRequest dados) {
        Ingrediente criado = ingredienteService.criar(dados);
        URI local = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(criado.getId()).toUri();
        return ResponseEntity.created(local).body(IngredienteResponse.de(criado));
    }

    @PutMapping("/{id}")
    public IngredienteResponse atualizar(@PathVariable Long id, @Valid @RequestBody IngredienteRequest dados) {
        return IngredienteResponse.de(ingredienteService.atualizar(id, dados));
    }

    @PatchMapping("/{id}/desativar")
    public IngredienteResponse desativar(@PathVariable Long id) {
        return IngredienteResponse.de(ingredienteService.desativar(id));
    }

    @PatchMapping("/{id}/reativar")
    public IngredienteResponse reativar(@PathVariable Long id) {
        return IngredienteResponse.de(ingredienteService.reativar(id));
    }

    /** 204 No Content; 409 se o ingrediente for usado em receitas. */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        ingredienteService.excluir(id);
        return ResponseEntity.noContent().build();
    }
}
