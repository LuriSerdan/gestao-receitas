package br.com.gestaoreceitas.controller;

import br.com.gestaoreceitas.dto.CategoriaForm;
import br.com.gestaoreceitas.dto.CategoriaResponse;
import br.com.gestaoreceitas.exception.ConflitoException;
import br.com.gestaoreceitas.exception.RecursoDuplicadoException;
import br.com.gestaoreceitas.service.CategoriaService;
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

/** Páginas de categorias. As regras ficam no CategoriaService. */
@Controller
@RequestMapping("/categorias")
public class CategoriaWebController {

    private static final String FORMULARIO = "categorias/formulario";

    private final CategoriaService categoriaService;

    public CategoriaWebController(CategoriaService categoriaService) {
        this.categoriaService = categoriaService;
    }

    @GetMapping
    public String listar(@RequestParam(required = false) String nome, Model model) {
        model.addAttribute("categorias", categoriaService.listar(nome).stream().map(CategoriaResponse::de).toList());
        model.addAttribute("contagem", categoriaService.contarReceitasPorCategoria());
        model.addAttribute("nome", nome);
        return "categorias/lista";
    }

    @GetMapping("/nova")
    public String nova(Model model) {
        model.addAttribute("form", new CategoriaForm());
        return FORMULARIO;
    }

    @PostMapping
    public String criar(@Valid @ModelAttribute("form") CategoriaForm form, BindingResult resultado,
                        RedirectAttributes redirect) {
        if (resultado.hasErrors()) {
            return FORMULARIO;
        }
        try {
            categoriaService.criar(form.paraRequisicao());
        } catch (RecursoDuplicadoException e) {
            resultado.rejectValue(e.getCampo(), "duplicado", e.getMessage());
            return FORMULARIO;
        }
        redirect.addFlashAttribute("sucesso", "Categoria cadastrada.");
        return "redirect:/categorias";
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Long id, Model model) {
        model.addAttribute("form", CategoriaForm.de(categoriaService.buscarPorId(id)));
        model.addAttribute("categoriaId", id);
        return FORMULARIO;
    }

    @PostMapping("/{id}")
    public String atualizar(@PathVariable Long id, @Valid @ModelAttribute("form") CategoriaForm form,
                            BindingResult resultado, Model model, RedirectAttributes redirect) {
        model.addAttribute("categoriaId", id);
        if (resultado.hasErrors()) {
            return FORMULARIO;
        }
        try {
            categoriaService.atualizar(id, form.paraRequisicao());
        } catch (RecursoDuplicadoException e) {
            resultado.rejectValue(e.getCampo(), "duplicado", e.getMessage());
            return FORMULARIO;
        }
        redirect.addFlashAttribute("sucesso", "Categoria atualizada.");
        return "redirect:/categorias";
    }

    @PostMapping("/{id}/excluir")
    public String excluir(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            categoriaService.excluir(id);
            redirect.addFlashAttribute("sucesso", "Categoria excluída.");
        } catch (ConflitoException e) {
            redirect.addFlashAttribute("erro", e.getMessage());
        }
        return "redirect:/categorias";
    }
}
