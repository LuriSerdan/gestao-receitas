package br.com.gestaoreceitas.controller;

import br.com.gestaoreceitas.dto.IngredienteResponse;
import br.com.gestaoreceitas.dto.MovimentacaoResponse;
import br.com.gestaoreceitas.service.EstoqueService;
import br.com.gestaoreceitas.service.IngredienteService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** Visão geral do estoque. As entradas são registradas na página de cada ingrediente. */
@Controller
@RequestMapping("/estoque")
public class EstoqueWebController {

    /** Ordem de exibição: o que precisa de atenção primeiro. */
    private static final Map<String, Integer> PRIORIDADE = Map.of(
            "ZERADO", 0, "BAIXO", 1, "OK", 2, "SEM_CONTROLE", 3);

    private final IngredienteService ingredienteService;
    private final EstoqueService estoqueService;

    public EstoqueWebController(IngredienteService ingredienteService, EstoqueService estoqueService) {
        this.ingredienteService = ingredienteService;
        this.estoqueService = estoqueService;
    }

    @GetMapping
    public String estoque(Model model) {
        List<IngredienteResponse> ingredientes = ingredienteService.listar(null, false).stream()
                .map(IngredienteResponse::de)
                .sorted(Comparator.comparing((IngredienteResponse i) -> PRIORIDADE.get(i.situacaoEstoque()))
                        .thenComparing(IngredienteResponse::nome, String.CASE_INSENSITIVE_ORDER))
                .toList();
        model.addAttribute("ingredientes", ingredientes);
        model.addAttribute("alertas", ingredientes.stream()
                .filter(i -> "ZERADO".equals(i.situacaoEstoque()) || "BAIXO".equals(i.situacaoEstoque()))
                .count());
        model.addAttribute("movimentacoes", estoqueService.movimentacoesRecentes().stream()
                .map(MovimentacaoResponse::de).toList());
        return "estoque/index";
    }
}
