package br.com.gestaoreceitas.controller;

import br.com.gestaoreceitas.dto.CadastroUsuarioForm;
import br.com.gestaoreceitas.dto.UsuarioResponse;
import br.com.gestaoreceitas.security.UsuarioAutenticado;
import br.com.gestaoreceitas.service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Endpoints de autenticação da API.
 *
 * O login é feito por POST /login (formulário), que cria a sessão;
 * as chamadas seguintes à API usam o mesmo cookie de sessão.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthApiController {

    private final UsuarioService usuarioService;

    public AuthApiController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    /** Dados do usuário logado. Sem login: 401. */
    @GetMapping("/me")
    public UsuarioResponse usuarioAtual(@AuthenticationPrincipal UsuarioAutenticado usuario) {
        return UsuarioResponse.de(usuarioService.buscarPorEmail(usuario.getUsername()));
    }

    /** Token CSRF exigido em POST, PUT, PATCH e DELETE (cabeçalho X-CSRF-TOKEN). */
    @GetMapping("/csrf")
    public Map<String, String> csrf(CsrfToken token) {
        return Map.of(
                "headerName", token.getHeaderName(),
                "parameterName", token.getParameterName(),
                "token", token.getToken());
    }

    /** Cadastro público: sempre cria um usuário comum (perfil USUARIO). */
    @PostMapping("/cadastro")
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioResponse cadastrar(@Valid @RequestBody CadastroUsuarioForm form) {
        return UsuarioResponse.de(usuarioService.cadastrarUsuario(form));
    }
}
