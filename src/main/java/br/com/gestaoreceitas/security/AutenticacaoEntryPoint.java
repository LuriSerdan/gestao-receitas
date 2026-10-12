package br.com.gestaoreceitas.security;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * O que fazer quando alguém sem login acessa algo protegido:
 * - API (/api/**): responde 401 em JSON;
 * - páginas web: redireciona para a tela de login.
 */
@Component
public class AutenticacaoEntryPoint implements AuthenticationEntryPoint {

    private final RespostaErroJson respostaErroJson;
    private final AuthenticationEntryPoint paginaLogin = new LoginUrlAuthenticationEntryPoint("/login");

    public AutenticacaoEntryPoint(RespostaErroJson respostaErroJson) {
        this.respostaErroJson = respostaErroJson;
    }

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
                         AuthenticationException authException) throws IOException, ServletException {
        if (RespostaErroJson.isApi(request)) {
            respostaErroJson.escrever(response, HttpServletResponse.SC_UNAUTHORIZED,
                    "Não autenticado", "Faça login para acessar este recurso.");
        } else {
            paginaLogin.commence(request, response, authException);
        }
    }
}
