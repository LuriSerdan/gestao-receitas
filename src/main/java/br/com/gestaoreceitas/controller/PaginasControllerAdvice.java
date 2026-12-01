package br.com.gestaoreceitas.controller;

import br.com.gestaoreceitas.exception.RecursoNaoEncontradoException;
import br.com.gestaoreceitas.security.UsuarioAutenticado;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Comportamento comum das páginas internas (não se aplica à API REST):
 * - nome e iniciais do usuário logado para a barra superior;
 * - página 404 quando um registro não existe.
 */
@ControllerAdvice(assignableTypes = {
        DashboardController.class,
        ReceitaWebController.class,
        IngredienteWebController.class,
        CategoriaWebController.class,
        RelatorioWebController.class,
        EstoqueWebController.class,
        ProducaoWebController.class,
        VendaWebController.class,
        AdminController.class
})
public class PaginasControllerAdvice {

    @ModelAttribute("usuarioNome")
    public String usuarioNome(Authentication autenticacao) {
        if (autenticacao == null) {
            return "";
        }
        if (autenticacao.getPrincipal() instanceof UsuarioAutenticado usuario) {
            return usuario.getNome();
        }
        return autenticacao.getName();
    }

    @ModelAttribute("usuarioIniciais")
    public String usuarioIniciais(Authentication autenticacao) {
        String nome = usuarioNome(autenticacao).trim();
        if (nome.isEmpty()) {
            return "?";
        }
        String[] partes = nome.split("\\s+");
        String iniciais = partes.length > 1
                ? partes[0].substring(0, 1) + partes[partes.length - 1].substring(0, 1)
                : partes[0].substring(0, 1);
        return iniciais.toUpperCase();
    }

    @ExceptionHandler(RecursoNaoEncontradoException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String naoEncontrado(RecursoNaoEncontradoException e, org.springframework.ui.Model model) {
        model.addAttribute("mensagem", e.getMessage());
        return "error/404";
    }
}
