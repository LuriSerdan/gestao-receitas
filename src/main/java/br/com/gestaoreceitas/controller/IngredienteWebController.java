package br.com.gestaoreceitas.controller;

import br.com.gestaoreceitas.dto.IngredienteForm;
import br.com.gestaoreceitas.dto.EntradaEstoqueRequest;
import br.com.gestaoreceitas.dto.IngredienteResponse;
import br.com.gestaoreceitas.dto.MedidaCaseiraRequest;
import br.com.gestaoreceitas.dto.MedidaCaseiraResponse;
import br.com.gestaoreceitas.dto.MovimentacaoResponse;
import br.com.gestaoreceitas.dto.UnidadeMedidaResponse;
import br.com.gestaoreceitas.exception.ConflitoException;
import br.com.gestaoreceitas.exception.RecursoDuplicadoException;
import br.com.gestaoreceitas.exception.RegraNegocioException;
import br.com.gestaoreceitas.model.UnidadeMedida;
import br.com.gestaoreceitas.service.EstoqueService;
import br.com.gestaoreceitas.service.HistoricoPrecoService;
import br.com.gestaoreceitas.service.IngredienteService;
import br.com.gestaoreceitas.service.MedidaCaseiraService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Arrays;
import java.util.List;

/** Páginas de ingredientes. As regras ficam no IngredienteService. */
@Controller
@RequestMapping("/ingredientes")
public class IngredienteWebController {

    private static final String FORMULARIO = "ingredientes/formulario";

    private final IngredienteService ingredienteService;
    private final HistoricoPrecoService historicoPrecoService;
    private final MedidaCaseiraService medidaCaseiraService;
    private final EstoqueService estoqueService;

    public IngredienteWebController(IngredienteService ingredienteService,
                                    HistoricoPrecoService historicoPrecoService,
                                    MedidaCaseiraService medidaCaseiraService,
                                    EstoqueService estoqueService) {
        this.ingredienteService = ingredienteService;
        this.historicoPrecoService = historicoPrecoService;
        this.medidaCaseiraService = medidaCaseiraService;
        this.estoqueService = estoqueService;
    }

    @ModelAttribute("unidades")
    public List<UnidadeMedidaResponse> unidades() {
        return Arrays.stream(UnidadeMedida.values()).map(UnidadeMedidaResponse::de).toList();
    }

    @GetMapping
    public String listar(@RequestParam(required = false) String nome,
                         @RequestParam(defaultValue = "false") boolean inativos, Model model) {
        model.addAttribute("ingredientes",
                ingredienteService.listar(nome, inativos).stream().map(IngredienteResponse::de).toList());
        model.addAttribute("nome", nome);
        model.addAttribute("inativos", inativos);
        return "ingredientes/lista";
    }

    @GetMapping("/novo")
    public String novo(Model model) {
        model.addAttribute("form", new IngredienteForm());
        return FORMULARIO;
    }

    @PostMapping
    public String criar(@Valid @ModelAttribute("form") IngredienteForm form, BindingResult resultado,
                        RedirectAttributes redirect) {
        if (resultado.hasErrors()) {
            return FORMULARIO;
        }
        try {
            ingredienteService.criar(form.paraRequisicao());
        } catch (RecursoDuplicadoException e) {
            resultado.rejectValue(e.getCampo(), "duplicado", e.getMessage());
            return FORMULARIO;
        }
        redirect.addFlashAttribute("sucesso", "Ingrediente cadastrado.");
        return "redirect:/ingredientes";
    }

    /** Detalhe do ingrediente com o histórico de preços e as medidas caseiras. */
    @GetMapping("/{id}")
    public String detalhe(@PathVariable Long id, Model model) {
        IngredienteResponse ingrediente = IngredienteResponse.de(ingredienteService.buscarPorId(id));
        UnidadeMedida unidadeCompra = ingrediente.unidadeMedida();
        model.addAttribute("ingrediente", ingrediente);
        model.addAttribute("historico", historicoPrecoService.listar(id));
        model.addAttribute("receitasQueUsam", ingredienteService.contarReceitas(id));
        model.addAttribute("medidas", medidaCaseiraService.listarDoIngrediente(id).stream()
                .map(MedidaCaseiraResponse::de).toList());
        model.addAttribute("unidadesMedida", Arrays.stream(UnidadeMedida.values())
                .filter(u -> u.isCompativelCom(unidadeCompra))
                .map(UnidadeMedidaResponse::de).toList());
        model.addAttribute("movimentacoes", estoqueService.movimentacoesDoIngrediente(id).stream()
                .map(MovimentacaoResponse::de).toList());
        return "ingredientes/detalhe";
    }

    @PostMapping("/{id}/entradas")
    public String registrarEntrada(@PathVariable Long id, @Valid @ModelAttribute EntradaEstoqueRequest entrada,
                                   BindingResult resultado, RedirectAttributes redirect) {
        if (resultado.hasErrors()) {
            redirect.addFlashAttribute("erro", resultado.getAllErrors().get(0).getDefaultMessage());
        } else {
            try {
                estoqueService.registrarEntrada(id, entrada);
                redirect.addFlashAttribute("sucesso", "Entrada registrada no estoque.");
            } catch (RegraNegocioException e) {
                redirect.addFlashAttribute("erro", e.getMessage());
            }
        }
        return "redirect:/ingredientes/" + id + "#estoque";
    }

    @PostMapping("/{id}/medidas")
    public String criarMedida(@PathVariable Long id, @Valid @ModelAttribute MedidaCaseiraRequest medida,
                              BindingResult resultado, RedirectAttributes redirect) {
        if (resultado.hasErrors()) {
            redirect.addFlashAttribute("erro", resultado.getAllErrors().get(0).getDefaultMessage());
        } else {
            try {
                String nome = medidaCaseiraService.criar(id, medida).getNome();
                redirect.addFlashAttribute("sucesso", "Medida \"" + nome + "\" cadastrada.");
            } catch (RecursoDuplicadoException | RegraNegocioException e) {
                redirect.addFlashAttribute("erro", e.getMessage());
            }
        }
        return "redirect:/ingredientes/" + id + "#medidas";
    }

    @PostMapping("/{id}/medidas/{medidaId}/excluir")
    public String excluirMedida(@PathVariable Long id, @PathVariable Long medidaId, RedirectAttributes redirect) {
        try {
            medidaCaseiraService.excluir(id, medidaId);
            redirect.addFlashAttribute("sucesso", "Medida excluída.");
        } catch (ConflitoException e) {
            redirect.addFlashAttribute("erro", e.getMessage());
        }
        return "redirect:/ingredientes/" + id + "#medidas";
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Long id, Model model) {
        var ingrediente = ingredienteService.buscarPorId(id);
        model.addAttribute("form", IngredienteForm.de(ingrediente));
        model.addAttribute("ingrediente", IngredienteResponse.de(ingrediente));
        return FORMULARIO;
    }

    @PostMapping("/{id}")
    public String atualizar(@PathVariable Long id, @Valid @ModelAttribute("form") IngredienteForm form,
                            BindingResult resultado, Model model, RedirectAttributes redirect) {
        model.addAttribute("ingrediente", IngredienteResponse.de(ingredienteService.buscarPorId(id)));
        if (resultado.hasErrors()) {
            return FORMULARIO;
        }
        try {
            ingredienteService.atualizar(id, form.paraRequisicao());
        } catch (RecursoDuplicadoException e) {
            resultado.rejectValue(e.getCampo(), "duplicado", e.getMessage());
            return FORMULARIO;
        } catch (ConflitoException e) {
            resultado.rejectValue("unidadeMedida", "conflito", e.getMessage());
            return FORMULARIO;
        }
        redirect.addFlashAttribute("sucesso", "Ingrediente atualizado. Os custos das receitas foram recalculados.");
        return "redirect:/ingredientes";
    }

    @PostMapping("/{id}/desativar")
    public String desativar(@PathVariable Long id, RedirectAttributes redirect) {
        String nome = ingredienteService.desativar(id).getNome();
        redirect.addFlashAttribute("sucesso", "Ingrediente \"" + nome + "\" desativado.");
        return "redirect:/ingredientes";
    }

    @PostMapping("/{id}/reativar")
    public String reativar(@PathVariable Long id, RedirectAttributes redirect) {
        String nome = ingredienteService.reativar(id).getNome();
        redirect.addFlashAttribute("sucesso", "Ingrediente \"" + nome + "\" reativado.");
        return "redirect:/ingredientes?inativos=true";
    }

    @PostMapping("/{id}/excluir")
    public String excluir(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            ingredienteService.excluir(id);
            redirect.addFlashAttribute("sucesso", "Ingrediente excluído.");
        } catch (ConflitoException e) {
            redirect.addFlashAttribute("erro", e.getMessage());
        }
        return "redirect:/ingredientes";
    }
}
