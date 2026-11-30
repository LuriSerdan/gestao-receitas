package br.com.gestaoreceitas.controller;

import br.com.gestaoreceitas.dto.CadastroUsuarioForm;
import br.com.gestaoreceitas.exception.RecursoDuplicadoException;
import br.com.gestaoreceitas.service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

/**
 * Páginas de login e de cadastro público.
 * O processamento do login e do logout é feito pelo próprio Spring Security.
 */
@Controller
public class AuthController {

    private final UsuarioService usuarioService;

    public AuthController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @GetMapping("/login")
    public String login(Authentication authentication, Model model) {
        if (authentication != null && authentication.isAuthenticated()) {
            return "redirect:/";
        }
        // Mostra o link da tela de primeiro acesso enquanto não houver administrador
        model.addAttribute("semAdministrador", !usuarioService.existeAdministrador());
        return "auth/login";
    }

    @GetMapping("/cadastro")
    public String formularioCadastro(Model model) {
        model.addAttribute("form", new CadastroUsuarioForm());
        return "auth/cadastro";
    }

    @PostMapping("/cadastro")
    public String cadastrar(@Valid @ModelAttribute("form") CadastroUsuarioForm form, BindingResult resultado) {
        if (resultado.hasErrors()) {
            return "auth/cadastro";
        }
        try {
            usuarioService.cadastrarUsuario(form);
        } catch (RecursoDuplicadoException e) {
            resultado.rejectValue(e.getCampo(), "duplicado", e.getMessage());
            return "auth/cadastro";
        }
        return "redirect:/login?cadastrado";
    }
}
