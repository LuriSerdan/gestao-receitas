package br.com.gestaoreceitas.controller;

import br.com.gestaoreceitas.dto.EntradaEstoqueRequest;
import br.com.gestaoreceitas.dto.IngredienteResponse;
import br.com.gestaoreceitas.dto.MovimentacaoResponse;
import br.com.gestaoreceitas.service.EstoqueService;
import br.com.gestaoreceitas.service.IngredienteService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Estoque: entradas, movimentações e alertas de estoque baixo. */
@RestController
@RequestMapping("/api/estoque")
public class EstoqueApiController {

    private final EstoqueService estoqueService;
    private final IngredienteService ingredienteService;

    public EstoqueApiController(EstoqueService estoqueService, IngredienteService ingredienteService) {
        this.estoqueService = estoqueService;
        this.ingredienteService = ingredienteService;
    }

    /** Últimas movimentações (de todos os ingredientes ou de um, com ?ingredienteId=). */
    @GetMapping("/movimentacoes")
    public List<MovimentacaoResponse> movimentacoes(@RequestParam(required = false) Long ingredienteId) {
        if (ingredienteId != null) {
            ingredienteService.buscarPorId(ingredienteId);
            return estoqueService.movimentacoesDoIngrediente(ingredienteId).stream()
                    .map(MovimentacaoResponse::de).toList();
        }
        return estoqueService.movimentacoesRecentes().stream().map(MovimentacaoResponse::de).toList();
    }

    /** Ingredientes ativos com estoque igual ou abaixo do mínimo. */
    @GetMapping("/alertas")
    public List<IngredienteResponse> alertas() {
        return estoqueService.estoqueBaixo().stream().map(IngredienteResponse::de).toList();
    }

    @PostMapping("/{ingredienteId}/entradas")
    public ResponseEntity<MovimentacaoResponse> entrada(@PathVariable Long ingredienteId,
                                                        @Valid @RequestBody EntradaEstoqueRequest dados) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(MovimentacaoResponse.de(estoqueService.registrarEntrada(ingredienteId, dados)));
    }
}
