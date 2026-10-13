package br.com.gestaoreceitas.controller;

import br.com.gestaoreceitas.dto.UsuarioResponse;
import br.com.gestaoreceitas.service.UsuarioService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * Área administrativa. O acesso a /admin/** é restrito ao perfil ADMIN
 * no SecurityConfig; usuários comuns recebem 403.
 */
@Controller
@RequestMapping("/admin")
public class AdminController {

    private final UsuarioService usuarioService;

    public AdminController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    /** Lista somente leitura dos usuários cadastrados (sem senhas). */
    @GetMapping("/usuarios")
    public String usuarios(Model model) {
        model.addAttribute("usuarios", usuarioService.listar().stream().map(UsuarioResponse::de).toList());
        return "admin/usuarios";
    }
}
