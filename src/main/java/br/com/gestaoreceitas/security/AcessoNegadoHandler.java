package br.com.gestaoreceitas.security;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.access.AccessDeniedHandlerImpl;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * O que fazer quando o acesso é negado (sem permissão ou token CSRF inválido):
 * - API (/api/**): responde 403 em JSON;
 * - páginas web: página de erro 403 (templates/error/403.html).
 */
@Component
public class AcessoNegadoHandler implements AccessDeniedHandler {

    private final RespostaErroJson respostaErroJson;
    private final AccessDeniedHandler paginaErro = new AccessDeniedHandlerImpl();

    public AcessoNegadoHandler(RespostaErroJson respostaErroJson) {
        this.respostaErroJson = respostaErroJson;
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
                       AccessDeniedException accessDeniedException) throws IOException, ServletException {
        if (RespostaErroJson.isApi(request)) {
            String mensagem = accessDeniedException instanceof CsrfException
                    ? "Token CSRF ausente ou inválido. Obtenha um em GET /api/auth/csrf."
                    : "Você não tem permissão para acessar este recurso.";
            respostaErroJson.escrever(response, HttpServletResponse.SC_FORBIDDEN, "Acesso negado", mensagem);
        } else {
            paginaErro.handle(request, response, accessDeniedException);
        }
    }
}
