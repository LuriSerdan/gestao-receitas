package br.com.gestaoreceitas.exception;

/**
 * Operação que conflita com o estado atual dos dados, como excluir uma
 * categoria que possui receitas (resulta em HTTP 409 na API).
 */
public class ConflitoException extends RuntimeException {

    public ConflitoException(String mensagem) {
        super(mensagem);
    }
}
