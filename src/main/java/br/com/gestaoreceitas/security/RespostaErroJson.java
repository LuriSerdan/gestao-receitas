package br.com.gestaoreceitas.security;

import br.com.gestaoreceitas.dto.ErroResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/** Escreve erros de segurança da API (401/403) no formato JSON padrão. */
@Component
public class RespostaErroJson {

    private final ObjectMapper objectMapper;

    public RespostaErroJson(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    /** Indica se a requisição é para a API REST (/api/**). */
    public static boolean isApi(HttpServletRequest request) {
        return request.getRequestURI().startsWith(request.getContextPath() + "/api/");
    }

    public void escrever(HttpServletResponse response, int status, String erro, String mensagem) throws IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        objectMapper.writeValue(response.getOutputStream(), ErroResponse.de(status, erro, mensagem));
    }
}
