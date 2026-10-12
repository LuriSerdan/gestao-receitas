package br.com.gestaoreceitas.exception;

/** Violação de uma regra de negócio (resulta em HTTP 400 na API). */
public class RegraNegocioException extends RuntimeException {

    public RegraNegocioException(String mensagem) {
        super(mensagem);
    }
}
