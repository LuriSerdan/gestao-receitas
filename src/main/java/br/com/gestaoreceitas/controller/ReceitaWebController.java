package br.com.gestaoreceitas.controller;

import br.com.gestaoreceitas.dto.CategoriaResponse;
import br.com.gestaoreceitas.dto.IngredienteOpcao;
import br.com.gestaoreceitas.dto.MedidaCaseiraResponse;
import br.com.gestaoreceitas.dto.ReceitaForm;
import br.com.gestaoreceitas.dto.ReceitaResponse;
import br.com.gestaoreceitas.dto.ReceitaResumoResponse;
import br.com.gestaoreceitas.dto.UnidadeMedidaResponse;
import br.com.gestaoreceitas.exception.ConflitoException;
import br.com.gestaoreceitas.exception.RegraNegocioException;
import br.com.gestaoreceitas.model.Receita;
import br.com.gestaoreceitas.model.UnidadeMedida;
import br.com.gestaoreceitas.service.CategoriaService;
import br.com.gestaoreceitas.service.IngredienteService;
import br.com.gestaoreceitas.service.MedidaCaseiraService;
import br.com.gestaoreceitas.service.ReceitaService;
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
import java.util.HashSet;
import java.util.Set;

/**
 * Páginas de receitas. Os cálculos e validações ficam no ReceitaService;
 * a pré-visualização do resumo financeiro usa POST /api/receitas/simular.
 */
@Controller
@RequestMapping("/receitas")
public class ReceitaWebController {

    private static final String FORMULARIO = "receitas/formulario";

    private final ReceitaService receitaService;
    private final CategoriaService categoriaService;
    private final IngredienteService ingredienteService;
    private final MedidaCaseiraService medidaCaseiraService;

    public ReceitaWebController(ReceitaService receitaService, CategoriaService categoriaService,
                                IngredienteService ingredienteService, MedidaCaseiraService medidaCaseiraService) {
        this.receitaService = receitaService;
        this.categoriaService = categoriaService;
        this.ingredienteService = ingredienteService;
        this.medidaCaseiraService = medidaCaseiraService;
    }

    @GetMapping
    public String listar(@RequestParam(required = false) String nome,
                         @RequestParam(required = false) Long categoriaId, Model model) {
        model.addAttribute("receitas",
                receitaService.listar(nome, categoriaId).stream().map(ReceitaResumoResponse::de).toList());
        model.addAttribute("categorias", categorias());
        model.addAttribute("nome", nome);
        model.addAttribute("categoriaId", categoriaId);
        return "receitas/lista";
    }

    @GetMapping("/{id}")
    public String detalhe(@PathVariable Long id, Model model) {
        model.addAttribute("receita", ReceitaResponse.de(receitaService.buscarPorId(id)));
        return "receitas/detalhe";
    }

    @GetMapping("/nova")
    public String nova(Model model) {
        ReceitaForm form = ReceitaForm.novo();
        model.addAttribute("form", form);
        prepararFormulario(model, form);
        return FORMULARIO;
    }

    @PostMapping
    public String criar(@Valid @ModelAttribute("form") ReceitaForm form, BindingResult resultado, Model model,
                        RedirectAttributes redirect) {
        if (resultado.hasErrors()) {
            prepararFormulario(model, form);
            return FORMULARIO;
        }
        try {
            Receita criada = receitaService.criar(form.paraRequisicao());
            redirect.addFlashAttribute("sucesso", "Receita cadastrada.");
            return "redirect:/receitas/" + criada.getId();
        } catch (RegraNegocioException e) {
            resultado.reject("regra", e.getMessage());
            prepararFormulario(model, form);
            return FORMULARIO;
        }
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Long id, Model model) {
        Receita receita = receitaService.buscarPorId(id);
        ReceitaForm form = ReceitaForm.de(receita);
        model.addAttribute("form", form);
        model.addAttribute("receita", ReceitaResponse.de(receita));
        prepararFormulario(model, form);
        return FORMULARIO;
    }

    @PostMapping("/{id}")
    public String atualizar(@PathVariable Long id, @Valid @ModelAttribute("form") ReceitaForm form,
                            BindingResult resultado, Model model, RedirectAttributes redirect) {
        model.addAttribute("receita", ReceitaResponse.de(receitaService.buscarPorId(id)));
        if (resultado.hasErrors()) {
            prepararFormulario(model, form);
            return FORMULARIO;
        }
        try {
            receitaService.atualizar(id, form.paraRequisicao());
            redirect.addFlashAttribute("sucesso", "Receita atualizada e custos recalculados.");
            return "redirect:/receitas/" + id;
        } catch (RegraNegocioException e) {
            resultado.reject("regra", e.getMessage());
            prepararFormulario(model, form);
            return FORMULARIO;
        }
    }

    @PostMapping("/{id}/excluir")
    public String excluir(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            receitaService.excluir(id);
        } catch (ConflitoException e) {
            redirect.addFlashAttribute("erro", e.getMessage());
            return "redirect:/receitas/" + id;
        }
        redirect.addFlashAttribute("sucesso", "Receita excluída.");
        return "redirect:/receitas";
    }

    /**
     * Dados das listas do formulário. Ingredientes desativados só aparecem se já estiverem
     * na receita (para não perder itens de receitas antigas).
     */
    private void prepararFormulario(Model model, ReceitaForm form) {
        Set<Long> idsNoFormulario = new HashSet<>(form.idsIngredientes());
        model.addAttribute("categorias", categorias());
        model.addAttribute("ingredientes", ingredienteService.listar(null, true).stream()
                .filter(i -> i.isAtivo() || idsNoFormulario.contains(i.getId()))
                .map(IngredienteOpcao::de)
                .toList());
        model.addAttribute("unidades", Arrays.stream(UnidadeMedida.values()).map(UnidadeMedidaResponse::de).toList());
        model.addAttribute("medidas", medidaCaseiraService.listarTodas().stream()
                .map(MedidaCaseiraResponse::de).toList());
    }

    private java.util.List<CategoriaResponse> categorias() {
        return categoriaService.listar(null).stream().map(CategoriaResponse::de).toList();
    }
}
