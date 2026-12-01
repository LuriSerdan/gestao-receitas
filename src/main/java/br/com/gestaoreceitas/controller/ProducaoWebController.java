package br.com.gestaoreceitas.controller;

import br.com.gestaoreceitas.dto.NecessidadeResponse;
import br.com.gestaoreceitas.dto.ProducaoRequest;
import br.com.gestaoreceitas.dto.ProducaoResponse;
import br.com.gestaoreceitas.dto.ReceitaResumoResponse;
import br.com.gestaoreceitas.exception.RegraNegocioException;
import br.com.gestaoreceitas.service.ProducaoService;
import br.com.gestaoreceitas.service.ReceitaService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Registro de produções. A página /producoes/nova mostra, antes de salvar, quanto
 * de cada ingrediente será consumido e se há estoque.
 */
@Controller
@RequestMapping("/producoes")
public class ProducaoWebController {

    private static final String FORMULARIO = "producoes/formulario";

    private final ProducaoService producaoService;
    private final ReceitaService receitaService;

    public ProducaoWebController(ProducaoService producaoService, ReceitaService receitaService) {
        this.producaoService = producaoService;
        this.receitaService = receitaService;
    }

    @GetMapping
    public String listar(Model model) {
        List<ProducaoResponse> producoes = producaoService.listar().stream().map(ProducaoResponse::de).toList();
        model.addAttribute("producoes", producoes);
        model.addAttribute("totalLotes", producoes.stream().mapToInt(ProducaoResponse::lotes).sum());
        model.addAttribute("totalPorcoes", producoes.stream().mapToInt(ProducaoResponse::porcoes).sum());
        model.addAttribute("custoTotal", producoes.stream().map(ProducaoResponse::custoTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add));
        return "producoes/lista";
    }

    @GetMapping("/nova")
    public String nova(@RequestParam(required = false) Long receitaId,
                       @RequestParam(defaultValue = "1") Integer lotes,
                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
                       LocalDate dataProducao,
                       @RequestParam(required = false) String observacao, Model model) {
        LocalDate data = dataProducao != null ? dataProducao : ProducaoService.hoje();
        prepararFormulario(model, new ProducaoRequest(receitaId, lotes, data, observacao));
        return FORMULARIO;
    }

    @PostMapping
    public String registrar(@Valid @ModelAttribute("producao") ProducaoRequest producao, BindingResult resultado,
                            Model model, RedirectAttributes redirect) {
        if (resultado.hasErrors()) {
            model.addAttribute("erro", resultado.getAllErrors().get(0).getDefaultMessage());
            prepararFormulario(model, producao);
            return FORMULARIO;
        }
        try {
            producaoService.registrar(producao);
        } catch (RegraNegocioException e) {
            model.addAttribute("erro", e.getMessage());
            prepararFormulario(model, producao);
            return FORMULARIO;
        }
        redirect.addFlashAttribute("sucesso", "Produção registrada e estoque atualizado.");
        return "redirect:/producoes";
    }

    private void prepararFormulario(Model model, ProducaoRequest producao) {
        model.addAttribute("producao", producao);
        model.addAttribute("receitas", receitaService.listar(null, null).stream()
                .map(ReceitaResumoResponse::de).toList());
        model.addAttribute("hoje", ProducaoService.hoje());
        List<NecessidadeResponse> necessidades = List.of();
        if (producao.receitaId() != null && producao.lotes() != null && producao.lotes() >= 1
                && producao.lotes() <= 1000) {
            necessidades = producaoService.necessidades(producao.receitaId(), producao.lotes());
        }
        model.addAttribute("necessidades", necessidades);
        model.addAttribute("estoqueSuficiente", necessidades.stream().allMatch(NecessidadeResponse::suficiente));
    }
}
