package br.com.gestaoreceitas.dto;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Formato padrão de erro da API.
 *
 * @param campos erros de validação por campo (vazio quando não se aplica)
 */
public record ErroResponse(int status, String erro, String mensagem, Map<String, String> campos,
                           LocalDateTime timestamp) {

    public static ErroResponse de(int status, String erro, String mensagem) {
        return new ErroResponse(status, erro, mensagem, Map.of(), LocalDateTime.now());
    }

    public static ErroResponse comCampos(int status, String erro, String mensagem, Map<String, String> campos) {
        return new ErroResponse(status, erro, mensagem, campos, LocalDateTime.now());
    }
}
