package br.com.gestaoreceitas.controller;

import br.com.gestaoreceitas.dto.IngredienteForm;
import br.com.gestaoreceitas.dto.IngredienteResponse;
import br.com.gestaoreceitas.dto.UnidadeMedidaResponse;
import br.com.gestaoreceitas.exception.ConflitoException;
import br.com.gestaoreceitas.exception.RecursoDuplicadoException;
import br.com.gestaoreceitas.model.UnidadeMedida;
import br.com.gestaoreceitas.service.HistoricoPrecoService;
import br.com.gestaoreceitas.service.IngredienteService;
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

    public IngredienteWebController(IngredienteService ingredienteService,
                                    HistoricoPrecoService historicoPrecoService) {
        this.ingredienteService = ingredienteService;
        this.historicoPrecoService = historicoPrecoService;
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

    /** Detalhe do ingrediente com o histórico de preços. */
    @GetMapping("/{id}")
    public String detalhe(@PathVariable Long id, Model model) {
        model.addAttribute("ingrediente", IngredienteResponse.de(ingredienteService.buscarPorId(id)));
        model.addAttribute("historico", historicoPrecoService.listar(id));
        model.addAttribute("receitasQueUsam", ingredienteService.contarReceitas(id));
        return "ingredientes/detalhe";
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
